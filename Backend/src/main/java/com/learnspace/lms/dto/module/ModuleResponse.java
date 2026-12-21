package com.learnspace.lms.dto.module;

import java.time.Instant;
import java.util.Objects;

/**
 * Response DTO representing a complete course module.
 *
 * Contains module information and its ordering
 * within the parent course.
 */
public record ModuleResponse(

        Long id,

        Long courseId,

        String title,

        String description,

        int sortOrder,

        Instant createdAt,

        Instant updatedAt

) {

    public ModuleResponse {

        Objects.requireNonNull(
                id,
                "Module identifier is required."
        );

        Objects.requireNonNull(
                courseId,
                "Course identifier is required."
        );

        Objects.requireNonNull(
                title,
                "Module title is required."
        );

        Objects.requireNonNull(
                createdAt,
                "Module creation timestamp is required."
        );

        Objects.requireNonNull(
                updatedAt,
                "Module update timestamp is required."
        );

        if (id <= 0 || courseId <= 0) {
            throw new IllegalArgumentException(
                    "Module and course identifiers must be greater than zero."
            );
        }

        if (title.isBlank()) {
            throw new IllegalArgumentException(
                    "Module title must not be blank."
            );
        }

        if (sortOrder <= 0) {
            throw new IllegalArgumentException(
                    "Module sort order must be greater than zero."
            );
        }

        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException(
                    "Module update timestamp cannot precede creation."
            );
        }
    }
}