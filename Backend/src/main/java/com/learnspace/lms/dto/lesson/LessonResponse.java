package com.learnspace.lms.dto.lesson;

import java.time.Instant;
import java.util.Objects;

/**
 * Response DTO representing a complete lesson.
 *
 * Contains lesson content, resource information,
 * publishing information and parent relationships.
 */
public record LessonResponse(

        Long id,

        Long moduleId,

        Long courseId,

        String title,

        String content,

        String videoUrl,

        String resourceUrl,

        int durationMinutes,

        int sortOrder,

        boolean published,

        Instant createdAt,

        Instant updatedAt

) {

    public LessonResponse {

        Objects.requireNonNull(
                id,
                "Lesson identifier is required."
        );

        Objects.requireNonNull(
                moduleId,
                "Module identifier is required."
        );

        Objects.requireNonNull(
                courseId,
                "Course identifier is required."
        );

        Objects.requireNonNull(
                title,
                "Lesson title is required."
        );

        Objects.requireNonNull(
                createdAt,
                "Lesson creation timestamp is required."
        );

        Objects.requireNonNull(
                updatedAt,
                "Lesson update timestamp is required."
        );

        if (id <= 0 || moduleId <= 0 || courseId <= 0) {

            throw new IllegalArgumentException(
                    "Lesson, module and course identifiers must be greater than zero."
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

        if (updatedAt.isBefore(createdAt)) {

            throw new IllegalArgumentException(
                    "Lesson update timestamp cannot precede creation."
            );
        }
    }
}