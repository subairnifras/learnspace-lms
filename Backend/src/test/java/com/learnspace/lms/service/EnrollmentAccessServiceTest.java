package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.security.CustomUserDetails;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnrollmentAccessServiceTest {

    private final EnrollmentRepository repository = mock(EnrollmentRepository.class);
    private final EnrollmentAccessService access =
            new EnrollmentAccessService(new CourseAccessService(repository), repository);
    private final User instructor = user(1);
    private final User student = user(2);
    private final Course course = new Course(instructor, "SE101", "Software Engineering");

    private final Enrollment record;

    EnrollmentAccessServiceTest() {
        ReflectionTestUtils.setField(course, "id", 10L);
        course.setStatus(PUBLISHED);
        record = new Enrollment(student, course);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void anonymousCannotProbeRecords() {
        assertThrows(InsufficientAuthenticationException.class, () -> access.requireDetail(3));
        verifyNoInteractions(repository);
    }

    @Test
    void studentHistoryIncludesCancelledArchivedRecordWithoutCourseAccess() {
        login(student, STUDENT);
        record.cancel();
        course.setStatus(ARCHIVED);
        when(repository.findStudentRecord(2L, 3L)).thenReturn(Optional.of(record));
        when(repository.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(record));
        assertSame(record, access.requireDetail(3));
        assertThrows(ResourceNotFoundException.class, () -> access.requireEnrollmentAllowed(course));
        assertThrows(InvalidResourceStateException.class, () -> access.requireReactivationAllowed(record));
        assertThrows(AccessDeniedException.class, () -> access.requireRosterAccess(course));
        assertThrows(AccessDeniedException.class, access::requireAdmin);
    }

    @Test
    void studentCannotFallBackToUnscopedRead() {
        login(student, STUDENT);
        assertThrows(ResourceNotFoundException.class, () -> access.requireDetail(3));
        verify(repository).findStudentRecord(2L, 3L);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void combinedRolesCanInspectOwnedCourse() {
        login(instructor, STUDENT, INSTRUCTOR);
        when(repository.findByIdAndCourse_Instructor_Id(3L, 1L)).thenReturn(Optional.of(record));
        assertSame(record, access.requireDetail(3));
        verify(repository).findStudentRecord(1L, 3L);
        access.requireRosterAccess(course);
        assertThrows(ResourceNotFoundException.class, () -> access.requireCancellationAllowed(record));
    }

    @Test
    void instructorCannotInspectOtherCourses() {
        login(student, INSTRUCTOR);
        assertThrows(ResourceNotFoundException.class, () -> access.requireRosterAccess(course));
        assertThrows(ResourceNotFoundException.class, () -> access.requireDetail(3));
        verify(repository).findByIdAndCourse_Instructor_Id(3L, 2L);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void adminOversightDoesNotPermitStudentWrites() {
        login(instructor, ADMIN);
        course.setStatus(ARCHIVED);
        access.requireAdmin();
        access.requireRosterAccess(course);
        when(repository.findById(3L)).thenReturn(Optional.of(record));
        assertSame(record, access.requireDetail(3));
        assertThrows(ResourceNotFoundException.class, () -> access.requireDetail(4));
        assertThrows(AccessDeniedException.class, () -> access.requireEnrollmentAllowed(course));
        assertThrows(AccessDeniedException.class, () -> access.requireCancellationAllowed(record));
        login(instructor, ADMIN, STUDENT);
        assertThrows(ResourceNotFoundException.class, () -> access.requireReactivationAllowed(record));
    }

    @Test
    void ownPublishedTransitionsRequireCorrectState() {
        login(student, STUDENT);
        assertEquals(2L, access.requireStudentId());
        access.requireEnrollmentAllowed(course);
        access.requireCancellationAllowed(record);
        assertThrows(InvalidResourceStateException.class, () -> access.requireReactivationAllowed(record));
        record.cancel();
        access.requireReactivationAllowed(record);
        assertThrows(InvalidResourceStateException.class, () -> access.requireCancellationAllowed(record));
    }

    @Test
    void completedIsTerminal() {
        login(student, STUDENT);
        record.complete();
        assertThrows(InvalidResourceStateException.class, () -> access.requireCancellationAllowed(record));
        assertThrows(InvalidResourceStateException.class, () -> access.requireReactivationAllowed(record));
    }

    @Test
    void instructorCannotJoinOrRejoinOwnCourseEvenAsAdmin() {
        login(instructor, STUDENT, INSTRUCTOR, ADMIN);
        Enrollment own = new Enrollment(instructor, course);
        assertThrows(AccessDeniedException.class, () -> access.requireEnrollmentAllowed(course));
        access.requireCancellationAllowed(own);
        own.cancel();
        assertThrows(AccessDeniedException.class, () -> access.requireReactivationAllowed(own));
    }

    @Test
    void draftIsConcealedBeforeStateChecks() {
        login(student, STUDENT);
        course.setStatus(DRAFT);
        assertThrows(ResourceNotFoundException.class, () -> access.requireEnrollmentAllowed(course));
        assertThrows(ResourceNotFoundException.class, () -> access.requireCancellationAllowed(record));
        assertThrows(ResourceNotFoundException.class, () -> access.requireReactivationAllowed(record));
    }

    @Test
    void visibleArchiveCannotBeModified() {
        login(student, STUDENT);
        course.setStatus(ARCHIVED);
        when(repository.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(record));
        assertThrows(InvalidResourceStateException.class, () -> access.requireEnrollmentAllowed(course));
        assertThrows(InvalidResourceStateException.class, () -> access.requireCancellationAllowed(record));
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
