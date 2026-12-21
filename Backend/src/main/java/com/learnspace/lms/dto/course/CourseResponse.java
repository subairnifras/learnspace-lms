package com.learnspace.lms.dto.course;

import com.learnspace.lms.enums.CourseStatus;

import java.time.Instant;
import java.util.Objects;

/**
 * Response DTO representing a complete course.
 *
 * Contains course information and a safe instructor summary.
 *
 * Sensitive instructor information is never exposed.
 */
public record CourseResponse(

        Long id,

        String courseCode,

        String title,

        String description,

        String thumbnailUrl,

        CourseStatus status,

        InstructorSummaryResponse instructor,

        Instant createdAt,

        Instant updatedAt

) {

    public CourseResponse {

        Objects.requireNonNull(
                id,
                "Course identifier is required."
        );

        Objects.requireNonNull(
                courseCode,
                "Course code is required."
        );

        Objects.requireNonNull(
                title,
                "Course title is required."
        );

        Objects.requireNonNull(
                status,
                "Course status is required."
        );

        Objects.requireNonNull(
                instructor,
                "Course instructor is required."
        );

        Objects.requireNonNull(
                createdAt,
                "Course creation timestamp is required."
        );

        Objects.requireNonNull(
                updatedAt,
                "Course update timestamp is required."
        );

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Course identifier must be greater than zero."
            );
        }

        if (courseCode.isBlank()) {

            throw new IllegalArgumentException(
                    "Course code must not be blank."
            );
        }

        if (title.isBlank()) {

            throw new IllegalArgumentException(
                    "Course title must not be blank."
            );
        }

        if (updatedAt.isBefore(createdAt)) {

            throw new IllegalArgumentException(
                    "Course update timestamp cannot precede creation."
            );
        }
    }
}