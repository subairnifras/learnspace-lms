package com.learnspace.lms.service;

import com.learnspace.lms.entity.*;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.ProgressResourceNotFoundException;
import com.learnspace.lms.exception.ReadOnlyProgressException;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class LessonProgressAccessServiceTest {

    private final EnrollmentRepository repository = mock(EnrollmentRepository.class);
    private final LessonProgressAccessService access = new LessonProgressAccessService(
            new EnrollmentAccessService(new CourseAccessService(repository), repository));
    private final User owner = user(1);
    private final User student = user(2);
    private final Course course = new Course(owner, "SE", "Intro");
    private final Enrollment enrollment = new Enrollment(student, course);
    private final Lesson lesson = new Lesson(new Module(course, "Module", 1), "Lesson", 1);

    LessonProgressAccessServiceTest() {
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(lesson, "id", 30L);
        lesson.setPublished(true);
        course.setStatus(PUBLISHED);
    }

    private static User user(long id) {
        var user = new User("Test", "User", "test" + id + "@example.org", "unused");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private void login(User user, RoleName... roles) {
        var principal = new CustomUserDetails(user, Set.of(roles));
        principal.eraseCredentials();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @CsvSource({
            "PUBLISHED,ACTIVE,200", "PUBLISHED,COMPLETED,409", "PUBLISHED,CANCELLED,404",
            "ARCHIVED,ACTIVE,409", "ARCHIVED,COMPLETED,409", "ARCHIVED,CANCELLED,404",
            "DRAFT,ACTIVE,404", "DRAFT,COMPLETED,404", "DRAFT,CANCELLED,404"
    })
    void studentEligibilityAppliesEvenWithExtraRoles(CourseStatus lifecycle, EnrollmentStatus status, int expected) {
        login(student, STUDENT, ADMIN, INSTRUCTOR);
        course.setStatus(lifecycle);
        switch (status) {
            case CANCELLED -> enrollment.cancel();
            case COMPLETED -> enrollment.complete();
            case ACTIVE -> { }
        }
        if (expected == 404) {
            assertThrows(ProgressResourceNotFoundException.class,
                    () -> access.requireLessonRead(course, enrollment, 30, lesson));
            assertThrows(ProgressResourceNotFoundException.class,
                    () -> access.requireLessonWrite(course, enrollment, 30, lesson));
        } else {
            access.requireLessonRead(course, enrollment, 30, lesson);
            if (expected == 409) {
                assertThrows(ReadOnlyProgressException.class,
                        () -> access.requireLessonWrite(course, enrollment, 30, lesson));
            } else {
                access.requireLessonWrite(course, enrollment, 30, lesson);
            }
        }
    }

    @Test
    void missingAndForeignEnrollmentsAreConcealed() {
        login(owner, INSTRUCTOR, STUDENT, ADMIN);
        assertEquals(1L, access.requireStudentId());
        assertThrows(ProgressResourceNotFoundException.class, () -> access.requireCourseRead(course, null));
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireLessonWrite(course, enrollment, 30, lesson));
    }

    @Test
    void concealHiddenAndMismatchedLessonsBeforeConflict() {
        login(student, STUDENT);
        course.setStatus(ARCHIVED);
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireLessonWrite(course, enrollment, 31, lesson));
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireLessonWrite(course, enrollment, 30, null));
        lesson.setPublished(false);
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireLessonWrite(course, enrollment, 30, lesson));
    }

    @Test
    void verifiesAllParentRelationships() {
        login(student, STUDENT);
        var other = new Course(owner, "SE2", "Other");
        ReflectionTestUtils.setField(other, "id", 11L);
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireCourseRead(course, new Enrollment(student, other)));
        lesson.setModule(new Module(other, "Other", 1));
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireLessonRead(course, enrollment, 30, lesson));
        ReflectionTestUtils.setField(lesson, "course", course);
        assertThrows(ProgressResourceNotFoundException.class,
                () -> access.requireLessonRead(course, enrollment, 30, lesson));
    }

    @Test
    void instructorReportsRequireOwnershipAndNeverAuthorizeStudentWrites() {
        login(owner, INSTRUCTOR);
        access.requireCourseReport(course);
        course.setStatus(ARCHIVED);
        access.requireCourseReport(course);
        assertThrows(AccessDeniedException.class, access::requireAdmin);
        login(student, INSTRUCTOR);
        assertThrows(ProgressResourceNotFoundException.class, () -> access.requireCourseReport(course));
        assertThrows(AccessDeniedException.class, () -> access.requireLessonWrite(course, enrollment, 30, lesson));
    }

    @Test
    void administratorCanReportAcrossOwnersButCannotSeeDraftsOrActAsStudent() {
        login(student, ADMIN);
        access.requireAdmin();
        access.requireCourseReport(course);
        course.setStatus(ARCHIVED);
        access.requireCourseReport(course);
        assertThrows(AccessDeniedException.class, access::requireStudentId);
        course.setStatus(DRAFT);
        assertThrows(ProgressResourceNotFoundException.class, () -> access.requireCourseReport(course));
        assertThrows(ProgressResourceNotFoundException.class, () -> access.requireCourseReport(null));
    }

    @Test
    void studentOnlyCannotProbeReportsEvenForMissingCourses() {
        login(student, STUDENT);
        access.requireLessonWrite(course, enrollment, 30, lesson);
        assertThrows(AccessDeniedException.class, () -> access.requireCourseReport(null));
        assertThrows(AccessDeniedException.class, access::requireAdmin);
    }

    @Test
    void anonymousAccessFailsBeforeScopeChecks() {
        assertThrows(InsufficientAuthenticationException.class, access::requireStudentId);
        assertThrows(InsufficientAuthenticationException.class, access::requireReportViewer);
        assertThrows(InsufficientAuthenticationException.class, access::requireAdmin);
    }
}
