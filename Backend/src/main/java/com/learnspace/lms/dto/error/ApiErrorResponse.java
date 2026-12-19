package com.learnspace.lms.dto.error;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Standardized error response returned by
 * LearnSpace LMS REST APIs.
 *
 * Internal exception details, stack traces,
 * credentials and rejected values must not
 * be included in API error responses.
 */
public record ApiErrorResponse(

        Instant timestamp,

        int status,

        String error,

        String code,

        String message,

        String path,

        List<FieldValidationError> fieldErrors

) {

    public ApiErrorResponse {

        Objects.requireNonNull(
                timestamp,
                "Timestamp is required"
        );

        Objects.requireNonNull(
                error,
                "Error description is required"
        );

        Objects.requireNonNull(
                code,
                "Error code is required"
        );

        Objects.requireNonNull(
                message,
                "Error message is required"
        );

        Objects.requireNonNull(
                path,
                "Request path is required"
        );

        if (status < 400 || status > 599) {
            throw new IllegalArgumentException(
                    "HTTP error status must be between 400 and 599"
            );
        }

        if (error.isBlank()) {
            throw new IllegalArgumentException(
                    "Error description must not be blank"
            );
        }

        if (code.isBlank()) {
            throw new IllegalArgumentException(
                    "Error code must not be blank"
            );
        }

        if (message.isBlank()) {
            throw new IllegalArgumentException(
                    "Error message must not be blank"
            );
        }

        if (path.isBlank()) {
            throw new IllegalArgumentException(
                    "Request path must not be blank"
            );
        }

        fieldErrors = fieldErrors == null
                ? List.of()
                : List.copyOf(fieldErrors);
    }

    /**
     * Creates an error response without field-level
     * validation errors.
     */
    public ApiErrorResponse(
            int status,
            String error,
            String code,
            String message,
            String path
    ) {

        this(
                Instant.now(),
                status,
                error,
                code,
                message,
                path,
                List.of()
        );
    }

    /**
     * Creates an error response with field-level
     * validation errors.
     */
    public ApiErrorResponse(
            int status,
            String error,
            String code,
            String message,
            String path,
            List<FieldValidationError> fieldErrors
    ) {

        this(
                Instant.now(),
                status,
                error,
                code,
                message,
                path,
                fieldErrors
        );
    }
}