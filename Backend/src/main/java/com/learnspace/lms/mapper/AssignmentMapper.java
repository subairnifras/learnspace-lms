package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.assignment.AssignmentResponse;
import com.learnspace.lms.dto.assignment.AssignmentSummaryResponse;
import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.enums.AssignmentStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public final class AssignmentMapper {

    public AssignmentResponse toResponse(Assignment assignment, Instant now) {
        var s = toSummaryResponse(assignment, now);
        return new AssignmentResponse(s.id(), s.courseId(), s.courseCode(), s.courseTitle(), s.title(),
                assignment.getDescription(), assignment.getInstructions(), s.dueAt(), s.maxMarks(),
                s.published(), s.status(), s.createdAt(), s.updatedAt());
    }

    // The caller supplies the same evaluation instant used for the repository query.
    public AssignmentSummaryResponse toSummaryResponse(Assignment assignment, Instant now) {
        var course = assignment.getCourse();
        Instant evaluation = now.truncatedTo(ChronoUnit.MICROS);
        AssignmentStatus status = AssignmentStatus.DRAFT;
        if (assignment.isPublished()) {
            status = evaluation.isBefore(assignment.getDueAt()) ? AssignmentStatus.OPEN : AssignmentStatus.CLOSED;
        }
        return new AssignmentSummaryResponse(assignment.getId(), course.getId(), course.getCourseCode(),
                course.getTitle(), assignment.getTitle(), assignment.getDueAt(), assignment.getMaxMarks(),
                assignment.isPublished(), status, assignment.getCreatedAt(), assignment.getUpdatedAt());
    }
}
