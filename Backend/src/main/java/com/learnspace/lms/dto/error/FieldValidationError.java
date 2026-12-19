package com.learnspace.lms.dto.error;

import java.util.Objects;

/**
 * Represents a validation error associated
 * with an individual request field.
 *
 * Rejected field values are intentionally excluded
 * to prevent exposure of sensitive information.
 */
public record FieldValidationError(
        String field,
        String message
) {

    public FieldValidationError {

        Objects.requireNonNull(
                field,
                "Field name is required"
        );

        Objects.requireNonNull(
                message,
                "Validation message is required"
        );

        if (field.isBlank()) {
            throw new IllegalArgumentException(
                    "Field name must not be blank"
            );
        }

        if (message.isBlank()) {
            throw new IllegalArgumentException(
                    "Validation message must not be blank"
            );
        }
    }
}