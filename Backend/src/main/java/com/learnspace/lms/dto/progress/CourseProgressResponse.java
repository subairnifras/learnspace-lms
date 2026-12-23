package com.learnspace.lms.dto.progress;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.learnspace.lms.enums.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record CourseProgressResponse(
        long courseId, String courseCode, String courseTitle, EnrollmentStatus enrollmentStatus,
        long totalLessons, long completedLessons, BigDecimal progressPercent, Instant lastAccessedAt
) {
    public CourseProgressResponse {
        Objects.requireNonNull(courseCode);
        Objects.requireNonNull(courseTitle);
        Objects.requireNonNull(enrollmentStatus);
        Objects.requireNonNull(progressPercent);
        if (courseId <= 0 || courseCode.isBlank() || courseTitle.isBlank()) {
            throw new IllegalArgumentException("Invalid course identity");
        }
        if (enrollmentStatus != EnrollmentStatus.ACTIVE && enrollmentStatus != EnrollmentStatus.COMPLETED) {
            throw new IllegalArgumentException("Ineligible enrollment status");
        }
        if (completedLessons < 0 || completedLessons > totalLessons) {
            throw new IllegalArgumentException("Invalid published lesson counts");
        }
        if ((completedLessons > 0 && lastAccessedAt == null) || (totalLessons == 0 && lastAccessedAt != null)) {
            throw new IllegalArgumentException("Last access is inconsistent with the lesson counts");
        }
        if (progressPercent.signum() < 0 || progressPercent.compareTo(BigDecimal.valueOf(100)) > 0
                || progressPercent.stripTrailingZeros().scale() > 2
                || (completedLessons == 0 && progressPercent.signum() != 0)
                || (totalLessons > 0 && completedLessons == totalLessons
                    && progressPercent.compareTo(BigDecimal.valueOf(100)) != 0)) {
            throw new IllegalArgumentException("Invalid progress percentage");
        }
    }
}
