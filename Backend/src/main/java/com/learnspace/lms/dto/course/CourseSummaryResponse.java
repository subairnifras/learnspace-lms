package com.learnspace.lms.dto.course;

import com.learnspace.lms.enums.CourseStatus;

import java.util.Objects;

/**
 * Lightweight course response for course listings.
 *
 * Excludes detailed course description and timestamps
 * to reduce unnecessary response payload.
 */
public record CourseSummaryResponse(

        Long id,

        String courseCode,

        String title,

        String thumbnailUrl,

        CourseStatus status,

        InstructorSummaryResponse instructor

) {

    public CourseSummaryResponse {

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
    }
}