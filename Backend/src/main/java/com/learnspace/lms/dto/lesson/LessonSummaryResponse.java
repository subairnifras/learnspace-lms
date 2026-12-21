package com.learnspace.lms.dto.lesson;

import java.util.Objects;

/**
 * Lightweight lesson response for lesson listings.
 *
 * Does not expose lesson content, video URLs or resource URLs.
 */
public record LessonSummaryResponse(

        Long id,

        Long moduleId,

        String title,

        int durationMinutes,

        int sortOrder,

        boolean published

) {

    public LessonSummaryResponse {

        Objects.requireNonNull(
                id,
                "Lesson identifier is required."
        );

        Objects.requireNonNull(
                moduleId,
                "Module identifier is required."
        );

        Objects.requireNonNull(
                title,
                "Lesson title is required."
        );

        if (id <= 0 || moduleId <= 0) {
            throw new IllegalArgumentException(
                    "Lesson and module identifiers must be greater than zero."
            );
        }

        if (title.isBlank()) {
            throw new IllegalArgumentException(
                    "Lesson title must not be blank."
            );
        }

        if (durationMinutes < 0) {
            throw new IllegalArgumentException(
                    "Lesson duration cannot be negative."
            );
        }

        if (sortOrder <= 0) {
            throw new IllegalArgumentException(
                    "Lesson sort order must be greater than zero."
            );
        }
    }
}