package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.DuplicateEnrollmentException;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.mapper.EnrollmentMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.security.CustomUserDetails;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnrollmentServiceTest {

    private final EnrollmentRepository records = mock(EnrollmentRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final CourseAccessService courseAccess = new CourseAccessService(records);
    private final EnrollmentService service = new EnrollmentService(records, courses, users,
            new EnrollmentAccessService(courseAccess, records), courseAccess, new EnrollmentMapper());
    private final User owner = user(1);
    private final User student = user(2);
    private final Course course = new Course(owner, "SE101", "Engineering");
    private final Enrollment record = new Enrollment(student, course);
    private final org.springframework.data.domain.PageRequest page =
            EnrollmentQueryPolicy.pageRequest(null, null, null, null);

    EnrollmentServiceTest() {
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(record, "id", 3L);
        course.setStatus(CourseStatus.PUBLISHED);
        login(student, STUDENT);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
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

    private void prepareCreation() {
        when(courses.lockForEnrollment(10)).thenReturn(Optional.of(course));
        when(users.findById(2L)).thenReturn(Optional.of(student));
    }

    private void prepareTransition() {
        when(records.findCourseIdForStudent(3, 2)).thenReturn(Optional.of(10L));
        when(courses.lockForEnrollment(10)).thenReturn(Optional.of(course));
        when(records.lockForStudent(3, 2, 10)).thenReturn(Optional.of(record));
    }

    @Test
    void createsForPrincipalOnlyAfterParentLockAndDuplicateCheck() {
        prepareCreation();
        when(records.saveAndFlush(any(Enrollment.class))).thenAnswer(call -> {
            Enrollment created = call.getArgument(0);
            assertSame(student, created.getStudent());
            assertSame(course, created.getCourse());
            ReflectionTestUtils.setField(created, "id", 5L);
            return created;
        });
        var response = service.enroll(10);
        assertEquals(5L, response.id());
        assertEquals(ACTIVE, response.status());
        assertNull(response.student());
        assertNull(response.completedAt());
        var order = inOrder(courses, records);
        order.verify(courses).lockForEnrollment(10);
        order.verify(records).existsByStudent_IdAndCourse_Id(2L, 10L);
        order.verify(records).saveAndFlush(any(Enrollment.class));
    }

    @Test
    void existingPairCannotBeRecreated() {
        prepareCreation();
        when(records.existsByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(true);
        assertThrows(DuplicateEnrollmentException.class, () -> service.enroll(10));
        verify(records, never()).saveAndFlush(any());
    }

    @Test
    void visibilityAndSelfOwnershipPrecedeDuplicateCheck() {
        prepareCreation();
        course.setStatus(CourseStatus.DRAFT);
        assertThrows(ResourceNotFoundException.class, () -> service.enroll(10));
        course.setStatus(CourseStatus.PUBLISHED);
        login(owner, STUDENT, INSTRUCTOR);
        assertThrows(AccessDeniedException.class, () -> service.enroll(10));
        verifyNoInteractions(records);
    }

    @ParameterizedTest
    @CsvSource({"23505,uk_enrollments_student_course,true", "23503,uk_enrollments_student_course,false",
            "23505,other,false", "23505,,false"})
    void translatesOnlyKnownUniqueViolation(String state, String name, boolean duplicate) {
        prepareCreation();
        var violation = new ConstraintViolationException("private", new SQLException("private", state), name);
        var failure = new DataIntegrityViolationException("private", violation);
        when(records.saveAndFlush(any(Enrollment.class))).thenThrow(failure);
        if (duplicate) {
            assertSame(failure, assertThrows(DuplicateEnrollmentException.class, () -> service.enroll(10)).getCause());
        } else {
            assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> service.enroll(10)));
        }
    }

    @Test
    void cancelAndReactivatePreserveRecordAndLockOrder() {
        prepareTransition();
        var start = record.getEnrolledAt();
        assertEquals(CANCELLED, service.cancel(3).status());
        var order = inOrder(records, courses);
        order.verify(records).findCourseIdForStudent(3, 2);
        order.verify(courses).lockForEnrollment(10);
        order.verify(records).lockForStudent(3, 2, 10);
        order.verify(records).flush();
        assertThrows(InvalidResourceStateException.class, () -> service.cancel(3));
        var restored = service.reactivate(3);
        assertEquals(3L, restored.id());
        assertEquals(start, restored.enrolledAt());
        assertEquals(ACTIVE, restored.status());
        assertThrows(InvalidResourceStateException.class, () -> service.reactivate(3));
        verify(records, times(2)).flush();
        verify(records, never()).saveAndFlush(any());
    }

    @Test
    void missingStudentScopeStopsBeforeParentLock() {
        assertThrows(ResourceNotFoundException.class, () -> service.cancel(3));
        verifyNoInteractions(courses);
    }

    @Test
    void missingOrMismatchedLockedRecordIsConcealed() {
        prepareTransition();
        ReflectionTestUtils.setField(record, "id", 4L);
        assertThrows(ResourceNotFoundException.class, () -> service.cancel(3));
        when(records.lockForStudent(3, 2, 10)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.reactivate(3));
        verify(records, never()).flush();
    }

    @Test
    void archiveAndCompletionBlockMutations() {
        prepareTransition();
        course.setStatus(CourseStatus.ARCHIVED);
        assertThrows(InvalidResourceStateException.class, () -> service.cancel(3));
        course.setStatus(CourseStatus.PUBLISHED);
        record.complete();
        assertThrows(InvalidResourceStateException.class, () -> service.cancel(3));
        assertThrows(InvalidResourceStateException.class, () -> service.reactivate(3));
        verify(records, never()).flush();
    }

    @Test
    void selfReadsIncludeCancelledHistoryAndOmitIdentity() {
        record.cancel();
        when(records.findStudentCourseRecord(2, 10)).thenReturn(Optional.of(record));
        when(records.findStudentRecord(2, 3)).thenReturn(Optional.of(record));
        when(records.findStudentHistory(2, CANCELLED, "%_", page))
                .thenReturn(new PageImpl<>(List.of(record), page, 1));
        assertNull(service.getEnrollment(3).student());
        assertNull(service.getMyEnrollment(10).student());
        assertThrows(ResourceNotFoundException.class, () -> service.getMyEnrollment(11));
        var item = service.getMyEnrollments(CANCELLED, " %_ ", null, null, null, null).content().getFirst();
        assertEquals(CANCELLED, item.status());
        assertNull(item.student());
    }

    @Test
    void instructorReadsOnlyOwnedRosterAndDetails() {
        login(owner, INSTRUCTOR);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(records.findByIdAndCourse_Instructor_Id(3L, 1L)).thenReturn(Optional.of(record));
        when(records.findInstructorRoster(10, 1, null, page))
                .thenReturn(new PageImpl<>(List.of(record), page, 1));
        assertNotNull(service.getEnrollment(3).student());
        assertNotNull(service.getCourseEnrollments(10, null, null, null, null, null).content().getFirst().student());
        login(student, INSTRUCTOR);
        assertThrows(ResourceNotFoundException.class,
                () -> service.getCourseEnrollments(10, null, null, null, null, null));
    }

    @Test
    void adminRosterFixesCourseAndAdminListCombinesFilters() {
        login(owner, ADMIN);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(records.findAdminEnrollments(null, 10L, null, null, null, page))
                .thenReturn(new PageImpl<>(List.of(), page, 0));
        when(records.findAdminEnrollments(2L, 10L, 1L, ACTIVE, "Eng", page))
                .thenReturn(new PageImpl<>(List.of(record), page, 1));
        assertTrue(service.getCourseEnrollments(10, null, null, null, null, null).content().isEmpty());
        var result = service.getAdminEnrollments(2L, 10L, 1L, ACTIVE, " Eng ", null, null, null, null);
        assertNotNull(result.content().getFirst().student());
        assertThrows(AccessDeniedException.class, () -> service.cancel(3));
    }

    @Test
    void deniedAndInvalidRequestsStopBeforeQueries() {
        assertThrows(AccessDeniedException.class,
                () -> service.getAdminEnrollments(null, null, null, null, null, null, null, null, null));
        assertThrows(AccessDeniedException.class,
                () -> service.getCourseEnrollments(10, null, null, null, null, null));
        assertThrows(RequestValidationException.class, () -> service.enroll(0));
        assertThrows(RequestValidationException.class, () -> service.cancel(-1));
        login(owner, ADMIN);
        assertThrows(RequestValidationException.class,
                () -> service.getAdminEnrollments(null, null, 0L, null, null, null, null, null, null));
        verifyNoInteractions(courses, records, users);
    }
}
