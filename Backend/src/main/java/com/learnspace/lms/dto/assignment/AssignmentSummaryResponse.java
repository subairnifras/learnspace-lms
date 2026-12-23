package com.learnspace.lms.dto.assignment;

import com.learnspace.lms.enums.AssignmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record AssignmentSummaryResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseTitle,
        String title,
        Instant dueAt,
        BigDecimal maxMarks,
        boolean published,
        AssignmentStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public AssignmentSummaryResponse {
        validate(id, courseId, courseCode, courseTitle, title,
                dueAt, maxMarks, published, status, createdAt, updatedAt);
    }

    static void validate(Long id, Long courseId, String courseCode, String courseTitle, String title,
                         Instant dueAt, BigDecimal maxMarks, boolean published, AssignmentStatus status,
                         Instant createdAt, Instant updatedAt) {
        Objects.requireNonNull(status, "status");
        if (id <= 0 || courseId <= 0 || courseCode.isBlank() || courseTitle.isBlank()
                || !AssignmentFields.title(title) || !AssignmentFields.deadline(dueAt)
                || !AssignmentFields.marks(maxMarks) || updatedAt.isBefore(createdAt)
                || published == (status == AssignmentStatus.DRAFT)) {
            throw new IllegalArgumentException("Invalid assignment response.");
        }
    }
}
