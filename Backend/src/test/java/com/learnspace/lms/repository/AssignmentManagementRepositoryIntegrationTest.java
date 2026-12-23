package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Submission;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.learnspace.lms.enums.CourseStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class AssignmentManagementRepositoryIntegrationTest extends AbstractRepositoryIntegrationTest {
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;

    private static final Instant NOW = Instant.parse("2027-02-15T17:00:00Z");
    private static final Instant FUTURE = NOW.plusNanos(1000);
    private static final PageRequest PAGE = PageRequest.of(0, 20, Sort.by("dueAt", "id"));
    private User owner, student, other;
    private Course course;
    private Enrollment enrollment;
    private Assignment draft, before, boundary, open;

    private <T> T save(T value) {
        entityManager.persist(value);
        return value;
    }

    private User user() {
        return save(new User("Test", "User", UUID.randomUUID() + "@example.org", "unused"));
    }

    private Course course(User instructor, CourseStatus status) {
        Course result = new Course(instructor, UUID.randomUUID().toString(), "Test");
        result.setStatus(status);
        return save(result);
    }

    private Assignment assignment(Course parent, String title, Instant due, boolean published) {
        var result = new Assignment(parent, title, due, BigDecimal.TEN);
        result.setPublished(published);
        return save(result);
    }

    @BeforeEach
    void seed() {
        owner = user();
        student = user();
        other = user();
        course = course(owner, PUBLISHED);
        enrollment = save(new Enrollment(student, course));
        draft = assignment(course, "Draft", FUTURE, false);
        before = assignment(course, "Past", NOW.minusNanos(1000), true);
        boundary = assignment(course, "Boundary", NOW, true);
        open = assignment(course, "Lab %_Test", FUTURE, true);
    }

    private List<Long> personal(String status) {
        return assignments.findStudentAssignments(student.getId(), null, status, NOW, null, null, null, PAGE)
                .map(Assignment::getId).getContent();
    }

    @Test
    void detailChecksCourseOwnershipEnrollmentAndPublication() {
        flushAndClear();
        long cid = course.getId();
        assertTrue(assignments.findInstructorAssignment(owner.getId(), cid, draft.getId()).isPresent());
        assertTrue(assignments.findInstructorAssignment(other.getId(), cid, draft.getId()).isEmpty());
        assertTrue(assignments.findInstructorAssignment(owner.getId(), -1, open.getId()).isEmpty());
        assertTrue(assignments.findStudentAssignment(student.getId(), cid, open.getId()).isPresent());
        assertTrue(assignments.findStudentAssignment(student.getId(), cid, draft.getId()).isEmpty());
        assertTrue(assignments.findStudentAssignment(other.getId(), cid, open.getId()).isEmpty());
        assertTrue(assignments.findStudentAssignment(student.getId(), -1, open.getId()).isEmpty());
    }

    @Test
    void exactDeadlineIsClosedAndUpcomingIsStrictlyFuture() {
        flushAndClear();
        assertEquals(List.of(before.getId(), boundary.getId()), personal("CLOSED"));
        assertEquals(List.of(open.getId()), personal("OPEN"));
        assertTrue(personal("DRAFT").isEmpty());
        var upcoming = assignments.findUpcomingAssignments(student.getId(), null, NOW, null, null, null, PAGE);
        assertEquals(List.of(open.getId()), upcoming.map(Assignment::getId).getContent());
        assertTrue(assignments.findUpcomingAssignments(student.getId(), null, FUTURE, null, null, null, PAGE).isEmpty());
    }

    @Test
    void visibilityAndCountsExcludeForeignDraftAndCancelledCourses() {
        for (CourseStatus status : List.of(DRAFT, PUBLISHED)) {
            Course c = course(owner, status);
            var record = save(new Enrollment(student, c));
            if (status == PUBLISHED) {
                record.cancel();
            }
            assignment(c, "Hidden", FUTURE, true);
        }
        assignment(course(other, PUBLISHED), "Unenrolled", FUTURE, true);
        flushAndClear();
        var page = assignments.findStudentAssignments(student.getId(), null, null, NOW, null, null, null,
                PageRequest.of(0, 1, PAGE.getSort()));
        assertEquals(3, page.getTotalElements());
        assertEquals(before.getId(), page.getContent().getFirst().getId());
        assertEquals(1, assignments.findUpcomingAssignments(student.getId(), null, NOW, null, null, null, PAGE)
                .getTotalElements());
    }

    @Test
    void archivedAndCompletedRemainInHistoryOnly() {
        course.setStatus(ARCHIVED);
        Course completed = course(other, PUBLISHED);
        var record = save(new Enrollment(student, completed));
        record.complete();
        var future = assignment(completed, "Later", FUTURE.plusSeconds(10), true);
        flushAndClear();
        assertEquals(List.of(open.getId(), future.getId()), personal("OPEN"));
        assertTrue(assignments.findUpcomingAssignments(student.getId(), null, NOW, null, null, null, PAGE).isEmpty());
        assertEquals(1, assignments.findStudentAssignments(student.getId(), completed.getId(), null, NOW,
                null, null, null, PAGE).getTotalElements());
    }

    @Test
    void literalSearchAndHalfOpenDateRangeApplyTogether() {
        assignment(course, "Lab XXTest", FUTURE, true);
        flushAndClear();
        var matches = assignments.findUpcomingAssignments(student.getId(), course.getId(), NOW,
                "%_tEsT", FUTURE, FUTURE.plusSeconds(1), PAGE);
        assertEquals(List.of(open.getId()), matches.map(Assignment::getId).getContent());
        assertTrue(assignments.findUpcomingAssignments(student.getId(), course.getId(), NOW,
                null, null, FUTURE, PAGE).isEmpty());
        assertEquals(1, assignments.findStudentAssignments(student.getId(), null, null, NOW,
                null, NOW, FUTURE, PAGE).getTotalElements());
    }

    @Test
    void instructorScopeAndStableOrderingSurvivePaging() {
        course.setStatus(DRAFT);
        flushAndClear();
        var page = PageRequest.of(2, 1, PAGE.getSort());
        var result = assignments.findInstructorAssignments(owner.getId(), course.getId(), null, NOW,
                null, null, null, page);
        assertEquals(4, result.getTotalElements());
        assertEquals(draft.getId(), result.getContent().getFirst().getId());
        assertEquals(open.getId(), assignments.findInstructorAssignments(owner.getId(), course.getId(), null,
                NOW, null, null, null, page.next()).getContent().getFirst().getId());
        assertTrue(assignments.findInstructorAssignments(other.getId(), course.getId(), null, NOW,
                null, null, null, PAGE).isEmpty());
        assertTrue(personal(null).isEmpty());
    }

    @Test
    void adminFiltersAreConjunctiveAndOutOfRangeRetainsTotal() {
        course.setStatus(ARCHIVED);
        flushAndClear();
        var result = assignments.findAdminAssignments(course.getId(), owner.getId(), "DRAFT", NOW,
                "draft", null, null, PAGE);
        assertEquals(draft.getId(), result.getContent().getFirst().getId());
        assertTrue(assignments.findAdminAssignments(course.getId(), other.getId(), null, NOW,
                null, null, null, PAGE).isEmpty());
        var pastEnd = assignments.findAdminAssignments(null, owner.getId(), "CLOSED", NOW,
                null, null, null, PAGE.next());
        assertTrue(pastEnd.isEmpty());
        assertEquals(2, pastEnd.getTotalElements());
    }

    @Test
    void ungradedSubmissionRemainsProtectedAfterCancellation() {
        assertFalse(submissions.existsByAssignment_Id(open.getId()));
        save(new Submission(open, student, "Work", null));
        entityManager.flush();
        assertEquals(1, assignments.findUpcomingAssignments(student.getId(), null, NOW, null, null, null, PAGE)
                .getTotalElements());
        enrollment.cancel();
        flushAndClear();
        assertTrue(submissions.existsByAssignment_Id(open.getId()));
        assertTrue(personal(null).isEmpty());
        assertTrue(assignments.findStudentAssignment(student.getId(), course.getId(), open.getId()).isEmpty());
    }
}
