package com.learnspace.lms.dto.enrollment;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.learnspace.lms.enums.EnrollmentStatus;

import java.time.Instant;
import java.util.Objects;

public record EnrollmentResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseTitle,
        EnrollmentStatus status,
        Instant enrolledAt,
        @JsonInclude(JsonInclude.Include.ALWAYS) Instant completedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) StudentSummaryResponse student
) {
    public EnrollmentResponse {
        validate(id, courseId, courseCode, courseTitle, status, enrolledAt, completedAt);
    }

    static void validate(Long id, Long courseId, String code, String title,
                         EnrollmentStatus status, Instant enrolledAt, Instant completedAt) {
        Objects.requireNonNull(id, "Enrollment ID is required");
        Objects.requireNonNull(courseId, "Course ID is required");
        Objects.requireNonNull(code, "Course code is required");
        Objects.requireNonNull(title, "Course title is required");
        Objects.requireNonNull(status, "Enrollment status is required");
        Objects.requireNonNull(enrolledAt, "Enrollment time is required");
        if (id <= 0 || courseId <= 0 || code.isBlank() || title.isBlank()) {
            throw new IllegalArgumentException("Expected positive IDs and nonblank course fields");
        }
        if ((status == EnrollmentStatus.COMPLETED) != (completedAt != null)) {
            throw new IllegalArgumentException("Only completed enrollments require a completion time");
        }
        if (completedAt != null && completedAt.isBefore(enrolledAt)) {
            throw new IllegalArgumentException("Completion cannot precede enrollment");
        }
    }
}
