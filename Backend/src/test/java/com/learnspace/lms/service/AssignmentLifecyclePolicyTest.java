package com.learnspace.lms.service;

import com.learnspace.lms.dto.assignment.CreateAssignmentRequest;
import com.learnspace.lms.dto.assignment.UpdateAssignmentRequest;
import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.exception.AssignmentDependencyConflictException;
import com.learnspace.lms.exception.InvalidAssignmentStateException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.mapper.AssignmentMapper;
import com.learnspace.lms.repository.SubmissionRepository;
import com.learnspace.lms.validation.RequestDtoValidator;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static com.learnspace.lms.dto.common.PatchField.*;
import static com.learnspace.lms.enums.AssignmentStatus.*;
import static com.learnspace.lms.enums.CourseStatus.ARCHIVED;
import static com.learnspace.lms.enums.CourseStatus.PUBLISHED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssignmentLifecyclePolicyTest {
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Instant NOW = Instant.parse("2030-01-01T10:00:00.123456Z");
    private static final Instant DUE = NOW.plusSeconds(60);
    private final SubmissionRepository submissions = mock(SubmissionRepository.class);
    private final AssignmentLifecyclePolicy policy = new AssignmentLifecyclePolicy(submissions,
            new RequestDtoValidator(FACTORY.getValidator()));
    private final Course course = new Course(new User("Test", "Owner", "test@example.org", "unused"), "SE", "Intro");
    private final Assignment assignment = new Assignment(course, "Brief", DUE, BigDecimal.TEN);
    private final AssignmentMapper mapper = new AssignmentMapper();

    AssignmentLifecyclePolicyTest() {
        course.setStatus(PUBLISHED);
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(assignment, "id", 50L);
        ReflectionTestUtils.setField(assignment, "createdAt", NOW.minusSeconds(10));
        ReflectionTestUtils.setField(assignment, "updatedAt", NOW);
        assignment.setDescription("Original");
    }

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    private CreateAssignmentRequest create(Instant due) {
        return new CreateAssignmentRequest(" Brief ", "Description", "Instructions", due, BigDecimal.TEN);
    }

    private UpdateAssignmentRequest deadline(Instant due) {
        return new UpdateAssignmentRequest(absent(), absent(), absent(), of(due), absent());
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "PUBLISHED"})
    void createsUnpublishedDraftAtNextMicrosecond(CourseStatus status) {
        course.setStatus(status);
        var next = NOW.plusNanos(1000);
        var draft = policy.createDraft(course, create(next), NOW.plusNanos(999));
        assertSame(course, draft.getCourse());
        assertFalse(draft.isPublished());
        assertEquals("Brief", draft.getTitle());
        assertEquals("Description", draft.getDescription());
        assertEquals("Instructions", draft.getInstructions());
        assertEquals(next, draft.getDueAt());
        assertEquals(new BigDecimal("10.00"), draft.getMaxMarks());
        verifyNoInteractions(submissions);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1000, 0, 1, 1001})
    void rejectsPastEqualOrOverpreciseDeadlinesBeforeMutation(long nanos) {
        var due = NOW.plusNanos(nanos);
        var creation = assertThrows(RequestValidationException.class,
                () -> policy.createDraft(course, create(due), NOW));
        assertEquals("dueAt", creation.getFieldErrors().getFirst().field());
        var patch = new UpdateAssignmentRequest(of("Changed"), absent(), absent(), of(due), absent());
        var update = assertThrows(RequestValidationException.class, () -> policy.update(assignment, patch, NOW));
        assertEquals("dueAt", update.getFieldErrors().getFirst().field());
        assertEquals("Brief", assignment.getTitle());
        assertEquals(DUE, assignment.getDueAt());
        verifyNoInteractions(submissions);
    }

    @Test
    void archivedCourseBlocksAllOperationsBeforeDependencyLookup() {
        course.setStatus(ARCHIVED);
        assertThrows(InvalidAssignmentStateException.class, () -> policy.createDraft(course, create(DUE), NOW));
        assertThrows(InvalidAssignmentStateException.class, () -> policy.update(assignment, deadline(DUE), NOW));
        assertThrows(InvalidAssignmentStateException.class, () -> policy.publish(assignment, NOW));
        assertThrows(InvalidAssignmentStateException.class, () -> policy.requireDeletable(assignment));
        assignment.setPublished(true);
        assertThrows(InvalidAssignmentStateException.class, () -> policy.unpublish(assignment));
        assertTrue(assignment.isPublished());
        verifyNoInteractions(submissions);
    }

    @Test
    void publishingRequiresPublishedCourseAndUnexpiredDraft() {
        course.setStatus(CourseStatus.DRAFT);
        assertThrows(InvalidAssignmentStateException.class, () -> policy.publish(assignment, NOW));
        course.setStatus(PUBLISHED);
        assertThrows(InvalidAssignmentStateException.class, () -> policy.publish(assignment, DUE));
        assertThrows(InvalidAssignmentStateException.class, () -> policy.publish(assignment, DUE.plusNanos(1000)));
        assertFalse(assignment.isPublished());
        policy.publish(assignment, DUE.minusNanos(1000));
        assertTrue(assignment.isPublished());
        assertThrows(InvalidAssignmentStateException.class, () -> policy.publish(assignment, NOW));
        assertThrows(InvalidAssignmentStateException.class, () -> policy.requireDeletable(assignment));
        verifyNoInteractions(submissions);
    }

    @Test
    void unpublishingClosedWorkWithoutSubmissionsAllowsDraftDeletion() {
        assignment.setPublished(true);
        assertEquals(CLOSED, mapper.toResponse(assignment, DUE).status());
        policy.unpublish(assignment);
        assertEquals(DRAFT, mapper.toResponse(assignment, DUE).status());
        assertThrows(InvalidAssignmentStateException.class, () -> policy.unpublish(assignment));
        policy.requireDeletable(assignment);
        verify(submissions, times(2)).existsByAssignment_Id(50L);
    }

    @Test
    void allowsFutureShorteningAndNullableClearsBeforeSubmissions() {
        assignment.setInstructions("Before");
        var patch = new UpdateAssignmentRequest(of("New"), of(null), of(null),
                of(NOW.plusNanos(1000)), of(BigDecimal.ONE));
        policy.update(assignment, patch, NOW);
        assertEquals("New", assignment.getTitle());
        assertNull(assignment.getDescription());
        assertNull(assignment.getInstructions());
        assertEquals(NOW.plusNanos(1000), assignment.getDueAt());
        assertEquals(new BigDecimal("1.00"), assignment.getMaxMarks());
        verify(submissions).existsByAssignment_Id(50L);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void omittedExpiredDeadlineIsPreserved(boolean published) {
        assignment.setPublished(published);
        var patch = new UpdateAssignmentRequest(of("Revised"), absent(), absent(), absent(), absent());
        policy.update(assignment, patch, DUE);
        assertEquals("Revised", assignment.getTitle());
        assertEquals("Original", assignment.getDescription());
        assertEquals(DUE, assignment.getDueAt());
        assertEquals(published ? CLOSED : DRAFT, mapper.toResponse(assignment, DUE).status());
    }

    @Test
    void rejectsProtectedFieldsByPresenceEvenWithAnExtension() {
        when(submissions.existsByAssignment_Id(50L)).thenReturn(true);
        assignment.setPublished(true);
        var later = of(DUE.plusSeconds(1));
        var before = mapper.toResponse(assignment, NOW);
        for (var patch : List.of(
                new UpdateAssignmentRequest(of("Brief"), absent(), absent(), later, absent()),
                new UpdateAssignmentRequest(absent(), of(null), absent(), later, absent()),
                new UpdateAssignmentRequest(absent(), absent(), of(null), later, absent()),
                new UpdateAssignmentRequest(absent(), absent(), absent(), later, of(BigDecimal.TEN)),
                new UpdateAssignmentRequest(of("New"), absent(), absent(), absent(), absent()),
                deadline(DUE), deadline(DUE.minusNanos(1000)))) {
            assertThrows(AssignmentDependencyConflictException.class, () -> policy.update(assignment, patch, NOW));
            assertEquals(before, mapper.toResponse(assignment, NOW));
        }
    }

    @Test
    void deadlineOnlyExtensionReopensClosedAssignmentAndPreservesBrief() {
        assignment.setPublished(true);
        when(submissions.existsByAssignment_Id(50L)).thenReturn(true);
        Instant now = DUE.plusSeconds(1);
        assertThrows(RequestValidationException.class, () -> policy.update(assignment, deadline(now), now));
        assertEquals(DUE, assignment.getDueAt());
        policy.update(assignment, deadline(now.plusNanos(1000)), now);
        assertEquals(OPEN, mapper.toResponse(assignment, now).status());
        assertEquals("Original", assignment.getDescription());
        assertEquals(new BigDecimal("10.00"), assignment.getMaxMarks());
        assertSame(course, assignment.getCourse());
    }

    @Test
    void lifecycleConflictsPrecedeDependencyConflicts() {
        when(submissions.existsByAssignment_Id(50L)).thenReturn(true);
        assertThrows(InvalidAssignmentStateException.class, () -> policy.unpublish(assignment));
        assertThrows(AssignmentDependencyConflictException.class, () -> policy.requireDeletable(assignment));
        assignment.setPublished(true);
        assertThrows(InvalidAssignmentStateException.class, () -> policy.requireDeletable(assignment));
        assertThrows(AssignmentDependencyConflictException.class, () -> policy.unpublish(assignment));
        assertTrue(assignment.isPublished());
        verify(submissions, times(2)).existsByAssignment_Id(50L);
    }

    @Test
    void entityAndRequestsUseTheSameTitleRules() {
        String padded = "\u2003\tProject\u2003";
        assignment.setTitle(padded);
        var request = new CreateAssignmentRequest(padded, null, null, DUE, BigDecimal.TEN);
        var patch = new UpdateAssignmentRequest(of(padded), absent(), absent(), absent(), absent());
        assertEquals("Project", assignment.getTitle());
        assertEquals(assignment.getTitle(), request.title());
        assertEquals(assignment.getTitle(), patch.title().value());
        for (String value : List.of("\u0001", "\u0001Project", "A\u007fB")) {
            assertThrows(IllegalArgumentException.class, () -> assignment.setTitle(value));
            assertFalse(new CreateAssignmentRequest(value, null, null, DUE, BigDecimal.TEN).isTitleValid());
            assertFalse(new UpdateAssignmentRequest(of(value), absent(), absent(), absent(), absent()).isTitleValid());
        }
        assertEquals("Project", assignment.getTitle());
    }

    @Test
    void invalidMixedPatchReturnsPublicFieldsWithoutPartialChanges() {
        var patch = new UpdateAssignmentRequest(of("New"), absent(), of("bad\0"), of(null), of(BigDecimal.ZERO));
        var error = assertThrows(RequestValidationException.class, () -> policy.update(assignment, patch, NOW));
        assertEquals(List.of("dueAt", "instructions", "maxMarks"),
                error.getFieldErrors().stream().map(e -> e.field()).toList());
        assertEquals("Brief", assignment.getTitle());
        verifyNoInteractions(submissions);
    }
}
