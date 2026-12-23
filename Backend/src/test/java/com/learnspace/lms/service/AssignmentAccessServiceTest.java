package com.learnspace.lms.service;

import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.AssignmentResourceNotFoundException;
import com.learnspace.lms.exception.InvalidAssignmentStateException;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static com.learnspace.lms.service.AssignmentAccessService.Scope;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssignmentAccessServiceTest {
    private final EnrollmentRepository repository = mock(EnrollmentRepository.class);
    private final AssignmentAccessService access = new AssignmentAccessService(
            new CourseAccessService(repository), repository);
    private final User owner = user(1);
    private final User student = user(2);
    private final Course course = new Course(owner, "SE", "Intro");
    private final Enrollment enrollment = new Enrollment(student, course);
    private final Instant due = Instant.parse("2030-01-01T00:00:00Z");
    private final Assignment assignment = new Assignment(course, "Brief", due, BigDecimal.TEN);

    AssignmentAccessServiceTest() {
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(assignment, "id", 30L);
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

    @Test
    void authenticationAndRoleChecksPrecedeLookup() {
        assertThrows(InsufficientAuthenticationException.class, () -> access.requireCourseRead(null));
        login(student, ADMIN);
        access.requireAdmin();
        assertThrows(AccessDeniedException.class, access::requireStudentId);
        assertThrows(AccessDeniedException.class, () -> access.requireWritableCourse(null));
        login(student, STUDENT);
        assertThrows(AccessDeniedException.class, access::requireAdmin);
        assertThrows(AccessDeniedException.class, access::requireInstructorId);
        verifyNoInteractions(repository);
    }

    @Test
    void draftCourseAndBriefAreVisibleToOwnerAndAdminButOnlyOwnerMayWrite() {
        course.setStatus(DRAFT);
        login(owner, INSTRUCTOR, STUDENT);
        assertEquals(Scope.OWNER, access.requireCourseRead(course));
        access.requireAssignmentRead(course, 30, assignment);
        access.requireWritableCourse(course);
        access.requireAssignmentWrite(course, 30, assignment);
        login(student, ADMIN, INSTRUCTOR);
        assertEquals(Scope.ADMIN, access.requireCourseRead(course));
        access.requireAssignmentRead(course, 30, assignment);
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireWritableCourse(course));
        verifyNoInteractions(repository);
    }

    @Test
    void concealWrongParentAndIdBeforeArchivedConflict() {
        login(owner, INSTRUCTOR);
        course.setStatus(ARCHIVED);
        var other = new Course(owner, "CS", "Other");
        ReflectionTestUtils.setField(other, "id", 11L);
        other.setStatus(ARCHIVED);
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireAssignmentRead(other, 30, assignment));
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireAssignmentWrite(other, 30, assignment));
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireAssignmentWrite(course, 31, assignment));
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireAssignmentWrite(course, 30, null));
        assertThrows(InvalidAssignmentStateException.class, () -> access.requireAssignmentWrite(course, 30, assignment));
        assertThrows(InvalidAssignmentStateException.class, () -> access.requireWritableCourse(course));
    }

    @ParameterizedTest
    @CsvSource({"PUBLISHED,ACTIVE,true", "PUBLISHED,COMPLETED,false", "ARCHIVED,ACTIVE,false", "ARCHIVED,COMPLETED,false"})
    void studentHistoryAndUpcomingDiffer(com.learnspace.lms.enums.CourseStatus status,
                                          String state, boolean upcoming) {
        login(student, STUDENT, INSTRUCTOR);
        course.setStatus(status);
        if (state.equals("COMPLETED")) {
            enrollment.complete();
        }
        when(repository.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(enrollment));
        assertEquals(Scope.STUDENT, access.requireCourseRead(course));
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireAssignmentRead(course, 30, assignment));
        assertFalse(access.isUpcoming(assignment, due.minusSeconds(1)));
        assignment.setPublished(true);
        access.requireAssignmentRead(course, 30, assignment);
        assertEquals(upcoming, access.isUpcoming(assignment, due.minusNanos(1000)));
        assertFalse(access.isUpcoming(assignment, due));
        assertFalse(access.isUpcoming(assignment, due.plusNanos(1000)));
    }

    @Test
    void publicMetadataAndIneligibleEnrollmentsNeverGrantRead() {
        login(student, STUDENT);
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireCourseRead(course));
        when(repository.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(enrollment));
        course.setStatus(DRAFT);
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireCourseRead(course));
        course.setStatus(PUBLISHED);
        enrollment.cancel();
        assertThrows(AssignmentResourceNotFoundException.class, () -> access.requireCourseRead(course));
    }

    @Test
    void adminStudentCannotUseAdminScopeForPersonalListings() {
        login(student, ADMIN, STUDENT);
        assertEquals(2L, access.requireStudentId());
        assignment.setPublished(true);
        assertEquals(Scope.ADMIN, access.requireCourseRead(course));
        assertFalse(access.isUpcoming(assignment, due.minusSeconds(1)));
        verify(repository).findByStudent_IdAndCourse_Id(2L, 10L);
    }
}
