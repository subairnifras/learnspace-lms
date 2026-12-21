package com.learnspace.lms.exception;

import com.learnspace.lms.dto.error.FieldValidationError;

import java.util.List;
import java.util.Objects;

/**
 * Indicates that a parsed request DTO has failed
 * Jakarta Bean Validation.
 */
public final class RequestValidationException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final List<FieldValidationError> fieldErrors;

    public RequestValidationException(
            List<FieldValidationError> fieldErrors
    ) {

        super("Request validation failed");

        Objects.requireNonNull(
                fieldErrors,
                "Field validation errors are required."
        );

        if (fieldErrors.isEmpty()) {

            throw new IllegalArgumentException(
                    "At least one validation error is required."
            );
        }

        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public List<FieldValidationError> getFieldErrors() {

        return fieldErrors;
    }
}
