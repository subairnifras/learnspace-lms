package com.learnspace.lms.validation;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.exception.RequestValidationException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Validates manually parsed request DTOs using
 * Jakarta Bean Validation.
 *
 * Converts internal validation property names into
 * public API field names without exposing rejected
 * values or sensitive request content.
 */
@Component
public final class RequestDtoValidator {

    private final Validator validator;

    public RequestDtoValidator(
            Validator validator
    ) {

        this.validator = Objects.requireNonNull(
                validator,
                "Validator is required."
        );
    }

    /**
     * Validates a request DTO and returns it when valid.
     *
     * @param request request DTO
     * @param <T> request DTO type
     * @return validated request DTO
     */
    public <T> T validate(T request) {

        Objects.requireNonNull(
                request,
                "Request DTO is required."
        );

        Set<ConstraintViolation<T>> violations =
                validator.validate(request);

        if (violations.isEmpty()) {

            return request;
        }

        List<FieldValidationError> fieldErrors =
                violations.stream()
                        .map(this::toFieldValidationError)
                        .distinct()
                        .sorted(
                                Comparator
                                        .comparing(
                                                FieldValidationError::field
                                        )
                                        .thenComparing(
                                                FieldValidationError::message
                                        )
                        )
                        .toList();

        throw new RequestValidationException(
                fieldErrors
        );
    }

    /**
     * Converts a constraint violation into a safe
     * API field validation error.
     */
    private FieldValidationError toFieldValidationError(
            ConstraintViolation<?> violation
    ) {

        String propertyName =
                violation.getPropertyPath().toString();

        String constraintName =
                violation.getConstraintDescriptor()
                        .getAnnotation()
                        .annotationType()
                        .getSimpleName();

        return new FieldValidationError(
                resolveFieldName(propertyName),
                resolveMessage(
                        propertyName,
                        constraintName
                )
        );
    }

    /**
     * Maps derived PATCH validation properties
     * to actual JSON request field names.
     */
    private String resolveFieldName(
            String propertyName
    ) {

        return switch (propertyName) {

            case "courseCodeValid" -> "courseCode";

            case "titleValid" -> "title";

            case "descriptionValid" -> "description";

            case "instructionsValid" -> "instructions";

            case "dueAtValid" -> "dueAt";

            case "maxMarksValid" -> "maxMarks";

            case "thumbnailUrlValid" -> "thumbnailUrl";

            case "contentValid" -> "content";

            case "videoUrlValid" -> "videoUrl";

            case "resourceUrlValid" -> "resourceUrl";

            case "durationMinutesValid" -> "durationMinutes";

            case "sortOrderValid" -> "sortOrder";

            case "updatePresent", "" -> "request";

            default -> propertyName;
        };
    }

    /**
     * Returns safe validation messages without using
     * raw rejected values or interpolated messages.
     */
    private String resolveMessage(
            String propertyName,
            String constraintName
    ) {

        if ("AssertTrue".equals(constraintName)) {

            return switch (propertyName) {

                case "updatePresent" ->
                        "At least one update field is required";

                case "courseCodeValid" ->
                        "Course code is invalid";

                case "titleValid" ->
                        "Title is invalid";

                case "dueAtValid" ->
                        "Deadline is required with at most microsecond precision";

                case "maxMarksValid" ->
                        "Maximum marks must be between 0.01 and 99999.99 with at most two decimal places";

                case "descriptionValid" ->
                        "Description exceeds the allowed length";

                case "thumbnailUrlValid",
                     "videoUrlValid",
                     "resourceUrlValid" ->
                        "Must be a valid HTTP or HTTPS URL";

                case "contentValid" ->
                        "Content exceeds the allowed length";

                case "durationMinutesValid" ->
                        "Duration must be a non-negative integer";

                case "sortOrderValid" ->
                        "Sort order must be a positive integer";

                default ->
                        "Field value is invalid";
            };
        }

        return switch (constraintName) {

            case "NotBlank", "NotEmpty", "NotNull" ->
                    "This field is required";

            case "Size" ->
                    "Field length is outside the allowed range";

            case "Pattern" ->
                    "Field format is invalid";

            case "Email" ->
                    "Email address is invalid";

            case "Positive" ->
                    "Field value must be greater than zero";

            case "PositiveOrZero" ->
                    "Field value cannot be negative";

            case "Min", "Max", "DecimalMin", "DecimalMax" ->
                    "Field value is outside the allowed range";

            case "ValidHttpUrl" ->
                    "Must be a valid HTTP or HTTPS URL";

            case "ValidPassword" ->
                    "Password does not meet the requirements";

            default ->
                    "Field value is invalid";
        };
    }
}
