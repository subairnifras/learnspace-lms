package com.learnspace.lms.service;

import com.learnspace.lms.dto.assignment.CreateAssignmentRequest;
import com.learnspace.lms.dto.assignment.UpdateAssignmentRequest;
import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.*;
import com.learnspace.lms.mapper.AssignmentMapper;
import com.learnspace.lms.repository.AssignmentRepository;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.SubmissionRepository;
import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.validation.RequestDtoValidator;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.dto.common.PatchField.*;
import static com.learnspace.lms.enums.AssignmentStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssignmentServiceTest {
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Instant NOW = Instant.parse("2030-01-01T12:00:00.123456Z");
    private static final Instant DUE = NOW.plusSeconds(10);
    private static final PageRequest PAGE = PageRequest.of(0, 20, Sort.by("dueAt", "id"));
    private final CourseRepository courses = mock(CourseRepository.class);
    private final AssignmentRepository assignments = mock(AssignmentRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final SubmissionRepository submissions = mock(SubmissionRepository.class);
    private final Clock clock = mock(Clock.class);
    private final AssignmentService service = new AssignmentService(courses, assignments,
            new AssignmentAccessService(new CourseAccessService(enrollments), enrollments),
            new AssignmentLifecyclePolicy(submissions, new RequestDtoValidator(FACTORY.getValidator())),
            new AssignmentMapper(), clock);
    private final User owner = user(1);
    private final User student = user(2);
    private final Course course = new Course(owner, "SE", "Intro");
    private final Assignment row = new Assignment(course, "Brief", DUE, BigDecimal.TEN);
    private final LinkedMultiValueMap<String, String> params = new LinkedMultiValueMap<>();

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

    private Assignment persisted(Assignment assignment) {
        ReflectionTestUtils.setField(assignment, "id", 50L);
        ReflectionTestUtils.setField(assignment, "createdAt", NOW.minusSeconds(60));
        ReflectionTestUtils.setField(assignment, "updatedAt", NOW);
        return assignment;
    }

    @BeforeEach
    void setup() {
        login(owner, INSTRUCTOR);
        ReflectionTestUtils.setField(course, "id", 10L);
        course.setStatus(CourseStatus.PUBLISHED);
        persisted(row);
        when(clock.instant()).thenReturn(NOW.plusNanos(999));
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(courses.lockOwnedCourse(10L, 1L)).thenReturn(Optional.of(course));
        when(assignments.lockAssignment(10L, 50L)).thenReturn(Optional.of(row));
        when(assignments.saveAndFlush(any(Assignment.class))).thenAnswer(i -> persisted(i.getArgument(0)));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    @Test
    void readsUseOneSnapshotAndAllMutationsOverrideReadOnly() {
        var defaults = AssignmentService.class.getAnnotation(Transactional.class);
        assertTrue(defaults.readOnly());
        assertEquals(Isolation.REPEATABLE_READ, defaults.isolation());
        var writes = Set.of("createAssignment", "updateAssignment", "deleteAssignment",
                "publishAssignment", "unpublishAssignment");
        for (var method : AssignmentService.class.getDeclaredMethods()) {
            if (writes.contains(method.getName())) {
                var tx = method.getAnnotation(Transactional.class);
                assertFalse(tx.readOnly());
                assertEquals(Isolation.READ_COMMITTED, tx.isolation());
            }
        }
    }

    @Test
    void createLocksParentAndGuardBeforeEvaluatingDraft() {
        course.setStatus(CourseStatus.DRAFT);
        var request = new CreateAssignmentRequest("New", null, "Work", DUE, BigDecimal.ONE);
        var result = service.createAssignment(10, request);
        assertEquals(50L, result.id());
        assertEquals(DRAFT, result.status());
        assertEquals("Work", result.instructions());
        var order = inOrder(courses, clock, assignments);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(assignments).lockGradeValidationGuard();
        order.verify(clock).instant();
        order.verify(assignments).saveAndFlush(any(Assignment.class));
        verify(assignments, never()).lockAssignment(anyLong(), anyLong());
    }

    @Test
    void updateLocksBeforeClockAndSubmissionCheckThenFlushes() {
        var patch = new UpdateAssignmentRequest(of("Edited"), absent(), absent(), absent(), absent());
        assertEquals("Edited", service.updateAssignment(10, 50, patch).title());
        var order = inOrder(courses, assignments, clock, submissions);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(assignments).lockGradeValidationGuard();
        order.verify(assignments).lockAssignment(10, 50);
        order.verify(clock).instant();
        order.verify(submissions).existsByAssignment_Id(50L);
        order.verify(assignments).saveAndFlush(row);
    }

    @Test
    void deadlineReachedDuringLockWaitBlocksPublication() {
        when(clock.instant()).thenReturn(DUE);
        assertThrows(InvalidAssignmentStateException.class, () -> service.publishAssignment(10, 50));
        var order = inOrder(courses, assignments, clock);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(assignments).lockGradeValidationGuard();
        order.verify(assignments).lockAssignment(10, 50);
        order.verify(clock).instant();
        assertFalse(row.isPublished());
        verify(assignments, never()).saveAndFlush(any());
    }

    @Test
    void publishAndUnpublishReturnFlushedStates() {
        assertEquals(OPEN, service.publishAssignment(10, 50).status());
        assertEquals(DRAFT, service.unpublishAssignment(10, 50).status());
        verify(assignments, times(2)).saveAndFlush(row);
        verify(submissions).existsByAssignment_Id(50L);
    }

    @Test
    void historicalSubmissionProtectsWorkButAllowsReopening() {
        when(submissions.existsByAssignment_Id(50L)).thenReturn(true);
        assertThrows(AssignmentDependencyConflictException.class, () -> service.deleteAssignment(10, 50));
        row.setPublished(true);
        row.setDueAt(NOW);
        assertThrows(AssignmentDependencyConflictException.class, () -> service.unpublishAssignment(10, 50));
        var mixed = new UpdateAssignmentRequest(of("Edited"), absent(), absent(), of(DUE), absent());
        assertThrows(AssignmentDependencyConflictException.class, () -> service.updateAssignment(10, 50, mixed));
        assertEquals(NOW, row.getDueAt());
        assertEquals("Brief", row.getTitle());
        verify(assignments, never()).delete(any());
        verify(assignments, never()).saveAndFlush(any());
        var extension = new UpdateAssignmentRequest(absent(), absent(), absent(), of(DUE), absent());
        assertEquals(OPEN, service.updateAssignment(10, 50, extension).status());
    }

    @Test
    void deleteChecksDependenciesBeforeDeleteAndFlush() {
        service.deleteAssignment(10, 50);
        var order = inOrder(courses, assignments, submissions);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(assignments).lockGradeValidationGuard();
        order.verify(assignments).lockAssignment(10, 50);
        order.verify(submissions).existsByAssignment_Id(50L);
        order.verify(assignments).delete(row);
        order.verify(assignments).flush();
    }

    private DataIntegrityViolationException violation(String state, String name) {
        return new DataIntegrityViolationException("database",
                new ConstraintViolationException("constraint", new SQLException("failure", state), name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"fk_submissions_assignment", "fk_submissions_assignment_course"})
    void recognizedSubmissionForeignKeysBecomeConflicts(String name) {
        var cause = violation("23503", name);
        doThrow(cause).when(assignments).flush();
        var error = assertThrows(AssignmentDependencyConflictException.class, () -> service.deleteAssignment(10, 50));
        assertSame(cause, error.getCause());
    }

    @Test
    void unknownConstraintOrStatePropagates() {
        for (var failure : List.of(violation("23503", "other"), violation("23505", "fk_submissions_assignment"))) {
            doThrow(failure).when(assignments).flush();
            assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> service.deleteAssignment(10, 50)));
        }
    }

    @Test
    void unauthenticatedAndMissingRolesFailBeforeLookup() {
        SecurityContextHolder.clearContext();
        assertThrows(InsufficientAuthenticationException.class, () -> service.getAssignment(10, 50));
        login(student, ADMIN);
        assertThrows(AccessDeniedException.class, () -> service.publishAssignment(10, 50));
        assertThrows(AccessDeniedException.class, () -> service.getMyAssignments(params));
        assertThrows(AccessDeniedException.class, () -> service.getUpcomingAssignments(params));
        login(student, STUDENT);
        assertThrows(AccessDeniedException.class, () -> service.getAdminAssignments(params));
        verifyNoInteractions(courses, assignments, submissions);
    }

    @Test
    void foreignOwnerAndWrongParentAreConcealedBeforeStateOrDependencyChecks() {
        login(student, INSTRUCTOR);
        assertThrows(AssignmentResourceNotFoundException.class, () -> service.deleteAssignment(10, 50));
        verifyNoInteractions(assignments);
        login(owner, INSTRUCTOR);
        course.setStatus(CourseStatus.ARCHIVED);
        assertThrows(AssignmentResourceNotFoundException.class, () -> service.deleteAssignment(10, 51));
        assertThrows(InvalidAssignmentStateException.class, () -> service.deleteAssignment(10, 50));
        verifyNoInteractions(submissions);
    }

    @Test
    void invalidIdsAndUnsupportedFiltersCannotReachAssignmentQueries() {
        assertThrows(RequestValidationException.class, () -> service.getAssignment(10, 0));
        assertThrows(RequestValidationException.class, () -> service.deleteAssignment(-1, 50));
        params.add("courseId", "20");
        assertThrows(RequestValidationException.class, () -> service.getCourseAssignments(10, params));
        verifyNoInteractions(assignments);
    }

    @Test
    void instructorUsesOwnerScopedDetailAndPage() {
        when(assignments.findInstructorAssignment(1, 10, 50)).thenReturn(Optional.of(row));
        when(assignments.findInstructorAssignments(1, 10, "DRAFT", NOW, null, null, null, PAGE))
                .thenReturn(new PageImpl<>(List.of(row), PAGE, 1));
        assertEquals(DRAFT, service.getAssignment(10, 50).status());
        params.add("status", "DRAFT");
        assertEquals(50L, service.getCourseAssignments(10, params).content().getFirst().id());
        verifyNoInteractions(enrollments);
    }

    @Test
    void adminCourseReadsStayBoundToPath() {
        login(student, ADMIN);
        course.setStatus(CourseStatus.DRAFT);
        when(assignments.findByIdAndCourse_Id(50L, 10L)).thenReturn(Optional.of(row));
        when(assignments.findAdminAssignments(10L, null, null, NOW, null, null, null, PAGE))
                .thenReturn(new PageImpl<>(List.of(row), PAGE, 1));
        assertEquals(DRAFT, service.getAssignment(10, 50).status());
        assertEquals(1, service.getCourseAssignments(10, params).totalElements());
        assertThrows(AssignmentResourceNotFoundException.class, () -> service.getAssignment(10, 51));
    }

    @Test
    void studentRequiresEnrollmentAndCannotReadDraft() {
        login(student, STUDENT, INSTRUCTOR);
        assertThrows(AssignmentResourceNotFoundException.class, () -> service.getCourseAssignments(10, params));
        verifyNoInteractions(assignments);
        var enrollment = new Enrollment(student, course);
        enrollment.complete();
        course.setStatus(CourseStatus.ARCHIVED);
        when(enrollments.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(enrollment));
        when(assignments.findStudentAssignment(2, 10, 50)).thenReturn(Optional.of(row));
        assertThrows(AssignmentResourceNotFoundException.class, () -> service.getAssignment(10, 50));
        row.setPublished(true);
        assertEquals(OPEN, service.getAssignment(10, 50).status());
        params.add("status", "DRAFT");
        when(assignments.findStudentAssignments(2, 10L, "DRAFT", NOW, null, null, null, PAGE))
                .thenReturn(new PageImpl<>(List.of(), PAGE, 0));
        assertEquals(0, service.getCourseAssignments(10, params).totalElements());
    }

    @Test
    void personalPagesAlwaysUseStudentIdAndOneMicrosecondSnapshotPerRead() {
        login(student, STUDENT, ADMIN);
        row.setPublished(true);
        when(clock.instant()).thenReturn(NOW.plusNanos(999), DUE);
        params.add("courseId", "10");
        params.add("search", "  Brief  ");
        when(assignments.findUpcomingAssignments(2, 10L, NOW, "Brief", null, null, PAGE))
                .thenReturn(new PageImpl<>(List.of(row), PAGE, 1));
        assertEquals(OPEN, service.getUpcomingAssignments(params).content().getFirst().status());
        params.add("status", "CLOSED");
        when(assignments.findStudentAssignments(2, 10L, "CLOSED", DUE, "Brief", null, null, PAGE))
                .thenReturn(new PageImpl<>(List.of(row), PAGE, 1));
        assertEquals(CLOSED, service.getMyAssignments(params).content().getFirst().status());
        verify(clock, times(2)).instant();
    }

    @Test
    void adminFiltersAndStableSortPreserveOutOfRangeTotals() {
        login(student, ADMIN);
        params.add("courseId", "10");
        params.add("instructorId", "1");
        params.add("status", "OPEN");
        params.add("search", "  50%_ ");
        params.add("dueFrom", NOW.toString());
        params.add("dueTo", DUE.toString());
        params.add("page", "3");
        params.add("sortBy", "maxMarks");
        params.add("sortDirection", "desc");
        var page = PageRequest.of(3, 20, Sort.by("maxMarks", "id").descending());
        when(assignments.findAdminAssignments(10L, 1L, "OPEN", NOW, "50%_", NOW, DUE, page))
                .thenReturn(new PageImpl<>(List.of(), page, 32));
        var result = service.getAdminAssignments(params);
        assertTrue(result.content().isEmpty());
        assertEquals(32, result.totalElements());
        assertEquals(2, result.totalPages());
        assertEquals(3, result.page());
    }
}
