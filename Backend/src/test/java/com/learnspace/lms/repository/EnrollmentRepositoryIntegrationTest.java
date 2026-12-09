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

    // Test fixture helpers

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
}