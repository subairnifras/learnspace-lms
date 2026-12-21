package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.security.CustomUserDetails;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static com.learnspace.lms.service.CourseAccessService.LessonVisibility.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseAccessServiceTest {

    private final EnrollmentRepository repository = mock(EnrollmentRepository.class);
    private final CourseAccessService access = new CourseAccessService(repository);
    private final User owner = user(1L);
    private final User other = user(2L);
    private final Course course = new Course(owner, "SE101", "Software Engineering");
    private final Module module = new Module(course, "Intro", 1);
    private final Lesson lesson = new Lesson(module, "Overview", 1);

    CourseAccessServiceTest() {
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(module, "id", 20L);
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsMissingForeignAndUnauthenticatedPrincipals() {
        assertThrows(InsufficientAuthenticationException.class, access::requireCatalogAccess);
        var context = SecurityContextHolder.getContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("1", null, List.of()));
        assertThrows(InsufficientAuthenticationException.class, access::requireCatalogAccess);
        var principal = new CustomUserDetails(owner, Set.of(INSTRUCTOR));
        context.setAuthentication(UsernamePasswordAuthenticationToken.unauthenticated(principal, null));
        assertThrows(InsufficientAuthenticationException.class, access::requireInstructorId);
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        assertThrows(AccessDeniedException.class, access::requireInstructorId);
    }

    @Test
    void rejectsDisabledAccount() {
        owner.setActive(false);
        login(owner, INSTRUCTOR);
        assertThrows(InsufficientAuthenticationException.class, () -> access.requireWritableCourse(course));
    }

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void catalogAndPublishedMetadataAreAvailableToSupportedRoles(RoleName role) {
        login(other, role);
        course.setStatus(PUBLISHED);
        access.requireCatalogAccess();
        access.requireCourseRead(course);
        verifyNoInteractions(repository);
    }

    @Test
    void roleSpecificListingsUseAuthenticatedIdentity() {
        login(other, STUDENT);
        assertEquals(2L, access.requireStudentId());
        assertThrows(AccessDeniedException.class, access::requireAdmin);
        assertThrows(AccessDeniedException.class, access::requireInstructorId);
        login(owner, INSTRUCTOR);
        assertEquals(1L, access.requireInstructorId());
        assertThrows(AccessDeniedException.class, access::requireStudentId);
        assertThrows(AccessDeniedException.class, access::requireAdmin);
    }

    @ParameterizedTest
    @EnumSource(CourseStatus.class)
    void administratorsHaveOversightWithoutInheritingOwnership(CourseStatus status) {
        course.setStatus(status);
        login(owner, ADMIN);
        access.requireAdmin();
        access.requireCourseRead(course);
        assertEquals(ALL, access.requireLearningAccess(course));
        access.requireLessonRead(course, 20L, lesson);
        assertThrows(AccessDeniedException.class, access::requireInstructorId);
        assertThrows(AccessDeniedException.class, () -> access.requireWritableCourse(course));
    }

    @Test
    void explicitInstructorRoleAllowsOwnerWritesUntilArchive() {
        login(owner, ADMIN, INSTRUCTOR);
        access.requireWritableCourse(course);
        course.setStatus(PUBLISHED);
        access.requireWritableCourse(course);
        course.setStatus(ARCHIVED);
        assertThrows(InvalidResourceStateException.class, () -> access.requireWritableCourse(course));
    }

    @ParameterizedTest
    @EnumSource(CourseStatus.class)
    void instructorAccessIsScopedToOwner(CourseStatus status) {
        course.setStatus(status);
        login(owner, INSTRUCTOR);
        access.requireCourseRead(course);
        assertEquals(ALL, access.requireLearningAccess(course));
        access.requireLessonRead(course, 20L, lesson);
        login(other, INSTRUCTOR);
        if (status != PUBLISHED) {
            assertThrows(ResourceNotFoundException.class, () -> access.requireCourseRead(course));
        }
        assertThrows(ResourceNotFoundException.class, () -> access.requireLearningAccess(course));
        assertThrows(ResourceNotFoundException.class, () -> access.requireWritableCourse(course));
        verifyNoInteractions(repository);
    }

    @Test
    void studentsCannotReadDraftOrWriteEvenWithMatchingOwnerId() {
        login(owner, STUDENT);
        assertThrows(ResourceNotFoundException.class, () -> access.requireCourseRead(course));
        assertThrows(ResourceNotFoundException.class, () -> access.requireLearningAccess(course));
        assertThrows(AccessDeniedException.class, () -> access.requireWritableCourse(course));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void eligibleStudentsCanOnlyReadPublishedLessons(CourseStatus status) {
        course.setStatus(status);
        login(other, STUDENT);
        Enrollment enrollment = new Enrollment(other, course);
        when(repository.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(enrollment));
        for (EnrollmentStatus expected : List.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED)) {
            if (expected == EnrollmentStatus.COMPLETED) {
                enrollment.complete();
            }
            access.requireCourseRead(course);
            assertEquals(PUBLISHED_ONLY, access.requireLearningAccess(course));
            lesson.setPublished(false);
            assertThrows(ResourceNotFoundException.class, () -> access.requireLessonRead(course, 20L, lesson));
            lesson.setPublished(true);
            access.requireLessonRead(course, 20L, lesson);
        }
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void missingAndCancelledEnrollmentsAreConcealed(CourseStatus status) {
        course.setStatus(status);
        login(other, STUDENT, INSTRUCTOR);
        assertThrows(ResourceNotFoundException.class, () -> access.requireLearningAccess(course));
        Enrollment cancelled = new Enrollment(other, course);
        cancelled.cancel();
        when(repository.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(cancelled));
        assertThrows(ResourceNotFoundException.class, () -> access.requireLearningAccess(course));
        if (status == ARCHIVED) {
            assertThrows(ResourceNotFoundException.class, () -> access.requireCourseRead(course));
        }
    }

    @Test
    void evenAdministratorsMustUseCorrectLessonParents() {
        login(other, ADMIN);
        assertThrows(ResourceNotFoundException.class, () -> access.requireLessonRead(course, 21L, lesson));
        Course unrelated = new Course(owner, "SE102", "Other");
        ReflectionTestUtils.setField(unrelated, "id", 11L);
        assertThrows(ResourceNotFoundException.class, () -> access.requireLessonRead(unrelated, 20L, lesson));
    }

    private static User user(long id) {
        User user = new User("Test", "User", "user" + id + "@example.org", "unused");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private void login(User user, RoleName... roles) {
        var principal = new CustomUserDetails(user, Set.of(roles));
        principal.eraseCredentials();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }
}
