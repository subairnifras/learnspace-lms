package com.learnspace.lms.dto.module;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a module within a course.
 *
 * Parent course identity originates from the request path.
 * Identifiers and timestamps are controlled by the backend.
 */
public record CreateModuleRequest(

        @NotBlank(
                message = "Module title is required."
        )
        @Size(
                max = 255,
                message = "Module title must not exceed 255 characters."
        )
        String title,

        @Size(
                max = 10000,
                message = "Module description must not exceed 10000 characters."
        )
        String description,

        @NotNull(
                message = "Module sort order is required."
        )
        @Positive(
                message = "Module sort order must be greater than zero."
        )
        Integer sortOrder

) {

    /**
     * Normalizes the module title before validation.
     */
    public CreateModuleRequest {

        if (title != null) {
            title = title.strip();
        }
    }

    /**
     * Prevents request content from appearing in logs.
     */
    @Override
    public String toString() {

        return "CreateModuleRequest[redacted]";
    }
}
