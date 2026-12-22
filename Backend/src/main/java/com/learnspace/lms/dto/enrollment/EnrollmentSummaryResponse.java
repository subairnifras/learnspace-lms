package com.learnspace.lms.dto.enrollment;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.learnspace.lms.enums.EnrollmentStatus;

import java.time.Instant;

public record EnrollmentSummaryResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseTitle,
        EnrollmentStatus status,
        Instant enrolledAt,
        @JsonInclude(JsonInclude.Include.ALWAYS) Instant completedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) StudentSummaryResponse student
) {
    public EnrollmentSummaryResponse {
        EnrollmentResponse.validate(id, courseId, courseCode, courseTitle, status, enrolledAt, completedAt);
    }
}
