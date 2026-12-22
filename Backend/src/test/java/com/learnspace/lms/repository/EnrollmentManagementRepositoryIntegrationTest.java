package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.UUID;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class EnrollmentManagementRepositoryIntegrationTest extends AbstractRepositoryIntegrationTest {

    @Autowired EnrollmentRepository enrollments;
    @Autowired CourseRepository courses;

    private final String key = UUID.randomUUID().toString();
    private final PageRequest page = PageRequest.of(0, 10, Sort.by("id"));
    private User owner, otherOwner, student, otherStudent;
    private Course published, archived, draft;
    private Enrollment active, cancelled, completed, hidden;

    @BeforeEach
    void seed() {
        owner = user();
        otherOwner = user();
        student = user();
        otherStudent = user();
        published = course(owner, PUBLISHED, "Alpha %_ " + key);
        archived = course(otherOwner, ARCHIVED, "Beta XY " + key);
        draft = course(owner, DRAFT, "Draft " + key);
        active = enroll(student, published);
        cancelled = enroll(student, archived);
        cancelled.cancel();
        completed = enroll(otherStudent, published);
        completed.complete();
        hidden = enroll(student, draft);
        flushAndClear();
    }

    @Test
    void studentLookupsIncludeCancelledHistoryButConcealDraftAndOtherStudents() {
        long id = student.getId();
        assertEquals(CANCELLED, enrollments.findStudentRecord(id, cancelled.getId()).orElseThrow().getStatus());
        assertEquals(cancelled.getId(), enrollments.findStudentCourseRecord(id, archived.getId())
                .orElseThrow().getId());
        assertTrue(enrollments.findStudentRecord(id, completed.getId()).isEmpty());
        assertTrue(enrollments.findStudentRecord(id, hidden.getId()).isEmpty());
        assertTrue(enrollments.findStudentCourseRecord(id, draft.getId()).isEmpty());
        assertTrue(enrollments.findStudentCourseRecord(otherStudent.getId(), archived.getId()).isEmpty());
    }

    @Test
    void historyAppliesVisibilityBeforeCountingAndPaging() {
        var sort = Sort.by("course.title").descending().and(Sort.by("id"));
        var first = enrollments.findStudentHistory(student.getId(), null, null, PageRequest.of(0, 1, sort));
        var second = enrollments.findStudentHistory(student.getId(), null, null, PageRequest.of(1, 1, sort));
        assertEquals(2, first.getTotalElements());
        assertEquals(2, first.getTotalPages());
        assertEquals(cancelled.getId(), first.getContent().getFirst().getId());
        assertEquals(active.getId(), second.getContent().getFirst().getId());
        assertTrue(enrollments.findStudentHistory(student.getId(), null, null,
                PageRequest.of(2, 1, sort)).isEmpty());
    }

    @Test
    void historyCombinesStudentStatusAndLiteralCaseInsensitiveSearch() {
        var matches = enrollments.findStudentHistory(student.getId(), ACTIVE, "aLpHa %_", page);
        assertEquals(List.of(active.getId()), matches.map(Enrollment::getId).getContent());
        assertTrue(enrollments.findStudentHistory(student.getId(), CANCELLED, "%_", page).isEmpty());
        assertEquals(1, enrollments.findStudentHistory(student.getId(), CANCELLED, null, page).getTotalElements());
        assertEquals(1, enrollments.findStudentHistory(otherStudent.getId(), COMPLETED, null, page).getTotalElements());
    }

    @Test
    void instructorDetailAndRosterRequireMatchingOwnerAndCourse() {
        assertTrue(enrollments.findByIdAndCourse_Instructor_Id(active.getId(), otherOwner.getId()).isEmpty());
        assertEquals(student.getId(), enrollments.findByIdAndCourse_Instructor_Id(active.getId(), owner.getId())
                .orElseThrow().getStudent().getId());
        assertTrue(enrollments.findInstructorRoster(published.getId(), otherOwner.getId(), null, page).isEmpty());
        assertEquals(2, enrollments.findInstructorRoster(published.getId(), owner.getId(), null,
                PageRequest.of(0, 1, Sort.by("id"))).getTotalElements());
        assertEquals(List.of(completed.getId()), enrollments.findInstructorRoster(
                published.getId(), owner.getId(), COMPLETED, page).map(Enrollment::getId).getContent());
    }

    @ParameterizedTest
    @EnumSource(Sort.Direction.class)
    void rosterPlacesMissingCompletionTimesLast(Sort.Direction direction) {
        var sorted = PageRequest.of(0, 5, Sort.by(new Sort.Order(direction, "completedAt").nullsLast(),
                new Sort.Order(direction, "id")));
        var result = enrollments.findInstructorRoster(published.getId(), owner.getId(), null, sorted);
        assertEquals(List.of(completed.getId(), active.getId()), result.map(Enrollment::getId).getContent());
    }

    @Test
    void adminFiltersAreConjunctiveAndCountAllStates() {
        var all = enrollments.findAdminEnrollments(null, null, null, null, key,
                PageRequest.of(0, 1, Sort.by("course.courseCode", "id")));
        assertEquals(4, all.getTotalElements());
        var filtered = enrollments.findAdminEnrollments(student.getId(), published.getId(),
                owner.getId(), ACTIVE, "ALPHA", page);
        assertEquals(List.of(active.getId()), filtered.map(Enrollment::getId).getContent());
        assertTrue(enrollments.findAdminEnrollments(student.getId(), published.getId(),
                otherOwner.getId(), ACTIVE, null, page).isEmpty());
        assertEquals(2, enrollments.findAdminEnrollments(null, published.getId(), null,
                null, null, page).getTotalElements());
        var literal = enrollments.findAdminEnrollments(null, null, null, null, "%_ " + key, page);
        assertEquals(List.of(active.getId(), completed.getId()), literal.map(Enrollment::getId).getContent());
    }

    @Test
    void parentLookupAndLockedRecordAreScopedIndependently() {
        long id = active.getId();
        assertTrue(enrollments.findCourseIdForStudent(id, otherStudent.getId()).isEmpty());
        long parent = enrollments.findCourseIdForStudent(id, student.getId()).orElseThrow();
        assertEquals(published.getId(), parent);
        assertEquals(PUBLISHED, courses.lockForEnrollment(parent).orElseThrow().getStatus());
        assertTrue(enrollments.lockForStudent(id, otherStudent.getId(), parent).isEmpty());
        assertTrue(enrollments.lockForStudent(id, student.getId(), draft.getId()).isEmpty());
        assertEquals(ACTIVE, enrollments.lockForStudent(id, student.getId(), parent).orElseThrow().getStatus());
        assertTrue(courses.lockForEnrollment(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void cancelledPairCannotBeInsertedAgain() {
        courses.lockForEnrollment(archived.getId()).orElseThrow();
        var duplicate = new Enrollment(student, archived);
        var failure = assertThrows(DataIntegrityViolationException.class, () -> enrollments.saveAndFlush(duplicate));
        assertInstanceOf(java.sql.SQLException.class, failure.getMostSpecificCause());
        assertEquals("23505", ((java.sql.SQLException) failure.getMostSpecificCause()).getSQLState());
    }

    private User user() {
        User user = new User("Enrollment", "Test", UUID.randomUUID() + "@example.org", "unused");
        entityManager.persist(user);
        return user;
    }

    private Course course(User instructor, CourseStatus state, String title) {
        Course course = new Course(instructor, UUID.randomUUID().toString(), title);
        course.setStatus(state);
        entityManager.persist(course);
        return course;
    }

    private Enrollment enroll(User learner, Course course) {
        Enrollment enrollment = new Enrollment(learner, course);
        entityManager.persist(enrollment);
        return enrollment;
    }
}
