package com.learnspace.lms.dto.assignment;

import com.learnspace.lms.enums.AssignmentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record AssignmentResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseTitle,
        String title,
        String description,
        String instructions,
        Instant dueAt,
        BigDecimal maxMarks,
        boolean published,
        AssignmentStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public AssignmentResponse {
        AssignmentSummaryResponse.validate(id, courseId, courseCode, courseTitle, title,
                dueAt, maxMarks, published, status, createdAt, updatedAt);
    }
}
