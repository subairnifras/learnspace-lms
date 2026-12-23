package com.learnspace.lms.service;

import com.learnspace.lms.dto.assignment.CreateAssignmentRequest;
import com.learnspace.lms.dto.assignment.UpdateAssignmentRequest;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.exception.AssignmentDependencyConflictException;
import com.learnspace.lms.exception.InvalidAssignmentStateException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.repository.SubmissionRepository;
import com.learnspace.lms.validation.RequestDtoValidator;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Apply after authorization and locking the course, V9 guard and any existing assignment, in order.
 * Supply the same post-lock evaluation instant used for response mapping.
 * Persistence and transaction boundaries belong to the caller.
 */
@Component
public final class AssignmentLifecyclePolicy {
    private final SubmissionRepository submissions;
    private final RequestDtoValidator validator;

    public AssignmentLifecyclePolicy(SubmissionRepository submissions, RequestDtoValidator validator) {
        this.submissions = submissions;
        this.validator = validator;
    }

    public Assignment createDraft(Course course, CreateAssignmentRequest request, Instant now) {
        requireEditable(course);
        validator.validate(request);
        requireFuture(request.dueAt(), now);
        var draft = new Assignment(course, request.title(), request.dueAt(), request.maxMarks());
        draft.setDescription(request.description());
        draft.setInstructions(request.instructions());
        return draft;
    }

    public void update(Assignment assignment, UpdateAssignmentRequest patch, Instant now) {
        requireEditable(assignment.getCourse());
        validator.validate(patch);
        if (patch.dueAt().present()) {
            requireFuture(patch.dueAt().value(), now);
        }

        // Presence matters even for a no-op value or an explicit null. Validate before any setter.
        boolean extensionOnly = patch.dueAt().hasValue()
                && patch.dueAt().value().isAfter(assignment.getDueAt())
                && patch.title().isAbsent() && patch.description().isAbsent()
                && patch.instructions().isAbsent() && patch.maxMarks().isAbsent();
        if (!extensionOnly) {
            requireNoSubmissions(assignment);
        }

        if (patch.title().present()) {
            assignment.setTitle(patch.title().value());
        }
        if (patch.description().present()) {
            assignment.setDescription(patch.description().value());
        }
        if (patch.instructions().present()) {
            assignment.setInstructions(patch.instructions().value());
        }
        if (patch.maxMarks().present()) {
            assignment.setMaxMarks(patch.maxMarks().value());
        }
        if (patch.dueAt().present()) {
            assignment.setDueAt(patch.dueAt().value());
        }
    }

    public void publish(Assignment assignment, Instant now) {
        if (assignment.getCourse().getStatus() != CourseStatus.PUBLISHED || assignment.isPublished()
                || !isFuture(assignment.getDueAt(), now)) {
            throw new InvalidAssignmentStateException();
        }
        assignment.setPublished(true);
    }

    public void unpublish(Assignment assignment) {
        requireEditable(assignment.getCourse());
        if (!assignment.isPublished()) {
            throw new InvalidAssignmentStateException();
        }
        requireNoSubmissions(assignment);
        assignment.setPublished(false);
    }

    public void requireDeletable(Assignment assignment) {
        requireEditable(assignment.getCourse());
        if (assignment.isPublished()) {
            throw new InvalidAssignmentStateException();
        }
        requireNoSubmissions(assignment);
    }

    private void requireNoSubmissions(Assignment assignment) {
        if (submissions.existsByAssignment_Id(assignment.getId())) {
            throw new AssignmentDependencyConflictException();
        }
    }

    private static void requireEditable(Course course) {
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new InvalidAssignmentStateException();
        }
    }

    private static boolean isFuture(Instant dueAt, Instant now) {
        return dueAt.isAfter(now.truncatedTo(ChronoUnit.MICROS));
    }

    private static void requireFuture(Instant dueAt, Instant now) {
        if (!isFuture(dueAt, now)) {
            throw new RequestValidationException(List.of(
                    new FieldValidationError("dueAt", "Deadline must be in the future")));
        }
    }
}
