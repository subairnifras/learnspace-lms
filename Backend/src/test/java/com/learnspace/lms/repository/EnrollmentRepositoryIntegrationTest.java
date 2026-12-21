package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentRepositoryIntegrationTest
        extends AbstractRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    // =========================================================
    // Test fixture helpers
    // =========================================================

    private User createUser(RoleName roleName) {

        User user = userRepository.saveAndFlush(
                new User(
                        "Integration",
                        roleName.name(),
                        roleName.name().toLowerCase(
                                java.util.Locale.ROOT
                        ) + "-" + UUID.randomUUID()
                                + "@example.test",
                        "test-password-hash"
                )
        );

        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow();

        userRoleRepository.saveAndFlush(
                new UserRole(user, role)
        );

        return user;
    }

    private Course createCourse(User instructor) {

        Course course = new Course(
                instructor,
                "IT-" + UUID.randomUUID(),
                "Enrollment Test Course"
        );

        course.setStatus(CourseStatus.PUBLISHED);

        return courseRepository.saveAndFlush(course);
    }

    private Enrollment createEnrollment(
            User student,
            Course course
    ) {

        return enrollmentRepository.saveAndFlush(
                new Enrollment(student, course)
        );
    }

    // =========================================================
    // Existing integration tests: IT027 - IT036
    // =========================================================

    // IT027
    @Test
    void shouldCreateAndRetrieveEnrollment() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long enrollmentId = enrollment.getId();
        Long studentId = student.getId();
        Long courseId = course.getId();

        flushAndClear();

        Enrollment retrieved = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow();

        assertEquals(
                studentId,
                retrieved.getStudent().getId()
        );

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertEquals(
                EnrollmentStatus.ACTIVE,
                retrieved.getStatus()
        );

        assertTrue(retrieved.isActive());

        assertNotNull(retrieved.getEnrolledAt());

        assertNull(retrieved.getCompletedAt());
    }

    // IT028
    @Test
    void shouldFindEnrollmentByStudentAndCourse() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long enrollmentId = enrollment.getId();
        Long studentId = student.getId();
        Long courseId = course.getId();

        flushAndClear();

        assertTrue(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_Id(
                                studentId,
                                courseId
                        )
        );

        Enrollment retrieved = enrollmentRepository
                .findByStudent_IdAndCourse_Id(
                        studentId,
                        courseId
                )
                .orElseThrow();

        assertEquals(
                enrollmentId,
                retrieved.getId()
        );
    }

    // IT029
    @Test
    void shouldCompleteActiveEnrollment() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long enrollmentId = enrollment.getId();

        enrollment.complete();

        enrollmentRepository.saveAndFlush(enrollment);

        flushAndClear();

        Enrollment retrieved = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow();

        assertEquals(
                EnrollmentStatus.COMPLETED,
                retrieved.getStatus()
        );

        assertTrue(retrieved.isCompleted());

        assertFalse(retrieved.isActive());

        assertNotNull(retrieved.getCompletedAt());

        assertFalse(
                retrieved.getCompletedAt()
                        .isBefore(retrieved.getEnrolledAt())
        );
    }

    // IT030
    @Test
    void shouldCancelActiveEnrollment() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long enrollmentId = enrollment.getId();

        enrollment.cancel();

        enrollmentRepository.saveAndFlush(enrollment);

        flushAndClear();

        Enrollment retrieved = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow();

        assertEquals(
                EnrollmentStatus.CANCELLED,
                retrieved.getStatus()
        );

        assertTrue(retrieved.isCancelled());

        assertFalse(retrieved.isActive());

        assertNull(retrieved.getCompletedAt());
    }

    // IT031
    @Test
    void shouldReactivateCancelledEnrollment() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long enrollmentId = enrollment.getId();

        enrollment.cancel();

        enrollmentRepository.saveAndFlush(enrollment);

        flushAndClear();

        Enrollment cancelled = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow();

        cancelled.reactivate();

        enrollmentRepository.saveAndFlush(cancelled);

        flushAndClear();

        Enrollment retrieved = enrollmentRepository
                .findById(enrollmentId)
                .orElseThrow();

        assertTrue(retrieved.isActive());

        assertEquals(
                EnrollmentStatus.ACTIVE,
                retrieved.getStatus()
        );

        assertNull(retrieved.getCompletedAt());
    }

    // IT032
    @Test
    void shouldRejectInvalidEnrollmentTransitions() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        assertThrows(
                IllegalStateException.class,
                enrollment::reactivate
        );

        enrollment.cancel();

        assertThrows(
                IllegalStateException.class,
                enrollment::complete
        );

        enrollment.reactivate();

        enrollment.complete();

        assertThrows(
                IllegalStateException.class,
                enrollment::cancel
        );

        assertThrows(
                IllegalStateException.class,
                enrollment::reactivate
        );

        assertThrows(
                IllegalStateException.class,
                enrollment::complete
        );

        enrollmentRepository.saveAndFlush(enrollment);

        Long enrollmentId = enrollment.getId();

        flushAndClear();

        assertTrue(
                enrollmentRepository
                        .findById(enrollmentId)
                        .orElseThrow()
                        .isCompleted()
        );
    }

    // IT033
    @Test
    void shouldCheckActiveEnrollmentStatus() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long studentId = student.getId();
        Long courseId = course.getId();

        assertTrue(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_IdAndStatus(
                                studentId,
                                courseId,
                                EnrollmentStatus.ACTIVE
                        )
        );

        enrollment.cancel();

        enrollmentRepository.saveAndFlush(enrollment);

        flushAndClear();

        assertFalse(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_IdAndStatus(
                                studentId,
                                courseId,
                                EnrollmentStatus.ACTIVE
                        )
        );

        assertTrue(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_IdAndStatus(
                                studentId,
                                courseId,
                                EnrollmentStatus.CANCELLED
                        )
        );
    }

    // IT034
    @Test
    void shouldRetrieveStudentEnrollments() {

        User student = createUser(RoleName.STUDENT);

        User instructor = createUser(
                RoleName.INSTRUCTOR
        );

        Course courseOne = createCourse(instructor);
        Course courseTwo = createCourse(instructor);
        Course courseThree = createCourse(instructor);

        createEnrollment(student, courseOne);

        Enrollment completed = createEnrollment(
                student,
                courseTwo
        );

        completed.complete();

        enrollmentRepository.saveAndFlush(completed);

        Enrollment cancelled = createEnrollment(
                student,
                courseThree
        );

        cancelled.cancel();

        enrollmentRepository.saveAndFlush(cancelled);

        Long studentId = student.getId();

        flushAndClear();

        List<Enrollment> enrollments =
                enrollmentRepository
                        .findAllByStudent_IdOrderByEnrolledAtDesc(
                                studentId
                        );

        assertEquals(3, enrollments.size());

        assertEquals(
                3L,
                enrollmentRepository
                        .countByStudent_Id(studentId)
        );

        assertEquals(
                1L,
                enrollmentRepository
                        .countByStudent_IdAndStatus(
                                studentId,
                                EnrollmentStatus.ACTIVE
                        )
        );

        assertEquals(
                1L,
                enrollmentRepository
                        .countByStudent_IdAndStatus(
                                studentId,
                                EnrollmentStatus.COMPLETED
                        )
        );

        assertEquals(
                1L,
                enrollmentRepository
                        .countByStudent_IdAndStatus(
                                studentId,
                                EnrollmentStatus.CANCELLED
                        )
        );

        assertEquals(
                1,
                enrollmentRepository
                        .findAllByStudent_IdAndStatusOrderByEnrolledAtDesc(
                                studentId,
                                EnrollmentStatus.ACTIVE
                        )
                        .size()
        );
    }

    // IT035
    @Test
    void shouldRetrieveCourseEnrollments() {

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        User studentOne = createUser(RoleName.STUDENT);
        User studentTwo = createUser(RoleName.STUDENT);
        User studentThree = createUser(RoleName.STUDENT);

        createEnrollment(studentOne, course);

        createEnrollment(studentTwo, course);

        Enrollment cancelled = createEnrollment(
                studentThree,
                course
        );

        cancelled.cancel();

        enrollmentRepository.saveAndFlush(cancelled);

        Long courseId = course.getId();

        flushAndClear();

        assertEquals(
                3,
                enrollmentRepository
                        .findAllByCourse_Id(courseId)
                        .size()
        );

        assertEquals(
                3L,
                enrollmentRepository
                        .countByCourse_Id(courseId)
        );

        assertEquals(
                2,
                enrollmentRepository
                        .findAllByCourse_IdAndStatus(
                                courseId,
                                EnrollmentStatus.ACTIVE
                        )
                        .size()
        );

        assertEquals(
                2L,
                enrollmentRepository
                        .countByCourse_IdAndStatus(
                                courseId,
                                EnrollmentStatus.ACTIVE
                        )
        );

        assertEquals(
                1L,
                enrollmentRepository
                        .countByCourse_IdAndStatus(
                                courseId,
                                EnrollmentStatus.CANCELLED
                        )
        );
    }

    // IT036
    @Test
    void shouldDeleteEnrollmentWithoutDependencies() {

        User student = createUser(RoleName.STUDENT);

        Course course = createCourse(
                createUser(RoleName.INSTRUCTOR)
        );

        Enrollment enrollment = createEnrollment(
                student,
                course
        );

        Long enrollmentId = enrollment.getId();
        Long studentId = student.getId();
        Long courseId = course.getId();

        enrollmentRepository.delete(enrollment);

        flushAndClear();

        assertFalse(
                enrollmentRepository.existsById(enrollmentId)
        );

        assertFalse(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_Id(
                                studentId,
                                courseId
                        )
        );

        assertTrue(
                userRepository.existsById(studentId)
        );

        assertTrue(
                courseRepository.existsById(courseId)
        );
    }

    // =========================================================
    // Phase 8: EnrollmentRepository integration tests
    // CM14 - CM15
    // =========================================================

    // CM14
    @Test
    void shouldPaginateEligibleStudentEnrollments() {

        User student = createUser(RoleName.STUDENT);
        User otherStudent = createUser(RoleName.STUDENT);
        User instructor = createUser(RoleName.INSTRUCTOR);

        Course first = createCourse(instructor);
        Course second = createCourse(instructor);
        Course third = createCourse(instructor);

        Enrollment active = createEnrollment(
                student,
                first
        );

        Enrollment completed = createEnrollment(
                student,
                second
        );

        completed.complete();

        enrollmentRepository.saveAndFlush(completed);

        Enrollment cancelled = createEnrollment(
                student,
                third
        );

        cancelled.cancel();

        enrollmentRepository.saveAndFlush(cancelled);

        createEnrollment(otherStudent, first);

        Long studentId = student.getId();
        Long activeId = active.getId();
        Long completedId = completed.getId();

        List<EnrollmentStatus> eligibleStatuses = List.of(
                EnrollmentStatus.ACTIVE,
                EnrollmentStatus.COMPLETED
        );

        flushAndClear();

        Page<Enrollment> firstPage = enrollmentRepository
                .findAllByStudent_IdAndStatusIn(
                        studentId,
                        eligibleStatuses,
                        PageRequest.of(
                                0,
                                1,
                                Sort.by("id").ascending()
                        )
                );

        Page<Enrollment> secondPage = enrollmentRepository
                .findAllByStudent_IdAndStatusIn(
                        studentId,
                        eligibleStatuses,
                        PageRequest.of(
                                1,
                                1,
                                Sort.by("id").ascending()
                        )
                );

        assertEquals(
                2L,
                firstPage.getTotalElements()
        );

        assertEquals(
                2,
                firstPage.getTotalPages()
        );

        assertEquals(
                1,
                firstPage.getNumberOfElements()
        );

        assertEquals(
                1,
                secondPage.getNumberOfElements()
        );

        assertEquals(
                activeId,
                firstPage.getContent().getFirst().getId()
        );

        assertEquals(
                completedId,
                secondPage.getContent().getFirst().getId()
        );

        assertEquals(
                EnrollmentStatus.ACTIVE,
                firstPage.getContent().getFirst().getStatus()
        );

        assertEquals(
                EnrollmentStatus.COMPLETED,
                secondPage.getContent().getFirst().getStatus()
        );

        assertTrue(firstPage.hasNext());

        assertTrue(secondPage.isLast());
    }

    // CM15
    @Test
    void shouldSearchAndPaginateEligibleStudentEnrollments() {

        User student = createUser(RoleName.STUDENT);
        User otherStudent = createUser(RoleName.STUDENT);
        User instructor = createUser(RoleName.INSTRUCTOR);

        String keyword = "Java-" + UUID.randomUUID();

        Course first = createCourse(instructor);

        first.setTitle(keyword + " Advanced");

        courseRepository.saveAndFlush(first);

        Course second = createCourse(instructor);

        second.setTitle(keyword + " Basics");

        courseRepository.saveAndFlush(second);

        Course third = createCourse(instructor);

        third.setTitle(keyword + " Cancelled");

        courseRepository.saveAndFlush(third);

        Course unrelated = createCourse(instructor);

        unrelated.setTitle("Unrelated Course");

        courseRepository.saveAndFlush(unrelated);

        Course otherCourse = createCourse(instructor);

        otherCourse.setTitle(keyword + " Other Student");

        courseRepository.saveAndFlush(otherCourse);

        Enrollment active = createEnrollment(
                student,
                first
        );

        Enrollment completed = createEnrollment(
                student,
                second
        );

        completed.complete();

        enrollmentRepository.saveAndFlush(completed);

        Enrollment cancelled = createEnrollment(
                student,
                third
        );

        cancelled.cancel();

        enrollmentRepository.saveAndFlush(cancelled);

        createEnrollment(student, unrelated);

        createEnrollment(otherStudent, otherCourse);

        Long studentId = student.getId();
        Long activeId = active.getId();
        Long completedId = completed.getId();

        List<EnrollmentStatus> eligibleStatuses = List.of(
                EnrollmentStatus.ACTIVE,
                EnrollmentStatus.COMPLETED
        );

        String search = keyword.toUpperCase(
                java.util.Locale.ROOT
        );

        flushAndClear();

        Page<Enrollment> firstPage = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_TitleContainingIgnoreCase(
                        studentId,
                        eligibleStatuses,
                        search,
                        PageRequest.of(
                                0,
                                1,
                                Sort.by("course.title").ascending()
                        )
                );

        Page<Enrollment> secondPage = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_TitleContainingIgnoreCase(
                        studentId,
                        eligibleStatuses,
                        search,
                        PageRequest.of(
                                1,
                                1,
                                Sort.by("course.title").ascending()
                        )
                );

        assertEquals(
                2L,
                firstPage.getTotalElements()
        );

        assertEquals(
                2,
                firstPage.getTotalPages()
        );

        assertEquals(
                activeId,
                firstPage.getContent().getFirst().getId()
        );

        assertEquals(
                completedId,
                secondPage.getContent().getFirst().getId()
        );

        assertTrue(firstPage.hasNext());

        assertTrue(secondPage.isLast());

        Page<Enrollment> noResults = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_TitleContainingIgnoreCase(
                        studentId,
                        eligibleStatuses,
                        "UNKNOWN-" + UUID.randomUUID(),
                        PageRequest.of(0, 20)
                );

        assertTrue(noResults.isEmpty());

        assertEquals(
                0L,
                noResults.getTotalElements()
        );
    }


    // CM19
    @Test
    void shouldFilterEligibleEnrollmentsByCourseStatus() {
        User student = createUser(RoleName.STUDENT);
        User otherStudent = createUser(RoleName.STUDENT);
        User instructor = createUser(RoleName.INSTRUCTOR);

        Course published = createCourse(instructor);
        Course archived = createCourse(instructor);
        Course draft = createCourse(instructor);
        Course cancelledCourse = createCourse(instructor);

        Enrollment active = createEnrollment(student, published);
        Enrollment completed = createEnrollment(student, archived);
        completed.complete();
        enrollmentRepository.saveAndFlush(completed);
        createEnrollment(student, draft);
        Enrollment cancelled = createEnrollment(student, cancelledCourse);
        cancelled.cancel();
        enrollmentRepository.saveAndFlush(cancelled);
        createEnrollment(otherStudent, published);

        archived.setStatus(CourseStatus.ARCHIVED);
        draft.setStatus(CourseStatus.DRAFT);
        courseRepository.saveAndFlush(archived);
        courseRepository.saveAndFlush(draft);

        Long studentId = student.getId();
        Long activeId = active.getId();
        Long completedId = completed.getId();
        List<EnrollmentStatus> enrollmentStatuses = List.of(
                EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED);
        List<CourseStatus> courseStatuses = List.of(
                CourseStatus.PUBLISHED, CourseStatus.ARCHIVED);
        flushAndClear();

        Page<Enrollment> first = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_StatusIn(
                        studentId, enrollmentStatuses, courseStatuses,
                        PageRequest.of(0, 1, Sort.by("id").ascending()));
        Page<Enrollment> second = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_StatusIn(
                        studentId, enrollmentStatuses, courseStatuses,
                        PageRequest.of(1, 1, Sort.by("id").ascending()));

        assertEquals(2L, first.getTotalElements());
        assertEquals(2, first.getTotalPages());
        assertEquals(1, first.getNumberOfElements());
        assertEquals(1, second.getNumberOfElements());
        assertEquals(activeId, first.getContent().getFirst().getId());
        assertEquals(completedId, second.getContent().getFirst().getId());
        assertEquals(CourseStatus.PUBLISHED,
                first.getContent().getFirst().getCourse().getStatus());
        assertEquals(CourseStatus.ARCHIVED,
                second.getContent().getFirst().getCourse().getStatus());
        assertTrue(first.hasNext());
        assertTrue(second.isLast());
    }

    // CM20
    @Test
    void shouldSearchEligibleEnrollmentsByCourseStatusAndTitle() {
        User student = createUser(RoleName.STUDENT);
        User otherStudent = createUser(RoleName.STUDENT);
        User instructor = createUser(RoleName.INSTRUCTOR);
        String keyword = "Filtering-" + UUID.randomUUID();

        Course published = createCourse(instructor);
        published.setTitle(keyword + " Basics");
        Course archived = createCourse(instructor);
        archived.setTitle(keyword + " Advanced");
        Course draft = createCourse(instructor);
        draft.setTitle(keyword + " Draft");
        Course cancelledCourse = createCourse(instructor);
        cancelledCourse.setTitle(keyword + " Cancelled");
        Course unrelated = createCourse(instructor);
        Course otherCourse = createCourse(instructor);
        otherCourse.setTitle(keyword + " Other Student");
        courseRepository.flush();

        Enrollment active = createEnrollment(student, published);
        Enrollment completed = createEnrollment(student, archived);
        completed.complete();
        enrollmentRepository.saveAndFlush(completed);
        createEnrollment(student, draft);
        Enrollment cancelled = createEnrollment(student, cancelledCourse);
        cancelled.cancel();
        enrollmentRepository.saveAndFlush(cancelled);
        createEnrollment(student, unrelated);
        createEnrollment(otherStudent, otherCourse);

        archived.setStatus(CourseStatus.ARCHIVED);
        draft.setStatus(CourseStatus.DRAFT);
        courseRepository.saveAndFlush(archived);
        courseRepository.saveAndFlush(draft);

        Long studentId = student.getId();
        Long activeId = active.getId();
        Long completedId = completed.getId();
        List<EnrollmentStatus> enrollmentStatuses = List.of(
                EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED);
        List<CourseStatus> courseStatuses = List.of(
                CourseStatus.PUBLISHED, CourseStatus.ARCHIVED);
        String search = keyword.toUpperCase(java.util.Locale.ROOT);
        flushAndClear();

        Page<Enrollment> first = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_StatusInAndCourse_TitleContainingIgnoreCase(
                        studentId, enrollmentStatuses, courseStatuses, search,
                        PageRequest.of(0, 1, Sort.by("course.title").ascending()));
        Page<Enrollment> second = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_StatusInAndCourse_TitleContainingIgnoreCase(
                        studentId, enrollmentStatuses, courseStatuses, search,
                        PageRequest.of(1, 1, Sort.by("course.title").ascending()));

        assertEquals(2L, first.getTotalElements());
        assertEquals(2, first.getTotalPages());
        assertEquals(1, first.getNumberOfElements());
        assertEquals(1, second.getNumberOfElements());
        assertEquals(completedId, first.getContent().getFirst().getId());
        assertEquals(activeId, second.getContent().getFirst().getId());
        assertTrue(first.hasNext());
        assertTrue(second.isLast());

        Page<Enrollment> empty = enrollmentRepository
                .findAllByStudent_IdAndStatusInAndCourse_StatusInAndCourse_TitleContainingIgnoreCase(
                        studentId, enrollmentStatuses, courseStatuses,
                        "UNKNOWN-" + UUID.randomUUID(), PageRequest.of(0, 20));
        assertTrue(empty.isEmpty());
        assertEquals(0L, empty.getTotalElements());
    }
}
