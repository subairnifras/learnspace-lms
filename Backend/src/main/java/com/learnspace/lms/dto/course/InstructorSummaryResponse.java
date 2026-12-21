package com.learnspace.lms.dto.course;

import java.util.Objects;

/**
 * Public instructor summary included in course responses.
 *
 * Exposes only the instructor identifier and display name.
 * Email addresses, credentials, roles and account status
 * are intentionally excluded.
 */
public record InstructorSummaryResponse(

        Long id,

        String firstName,

        String lastName

) {

    /**
     * Validates the response data.
     */
    public InstructorSummaryResponse {

        Objects.requireNonNull(
                id,
                "Instructor identifier is required."
        );

        Objects.requireNonNull(
                firstName,
                "Instructor first name is required."
        );

        Objects.requireNonNull(
                lastName,
                "Instructor last name is required."
        );

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "Instructor identifier must be greater than zero."
            );
        }

        if (firstName.isBlank()) {

            throw new IllegalArgumentException(
                    "Instructor first name must not be blank."
            );
        }

        if (lastName.isBlank()) {

            throw new IllegalArgumentException(
                    "Instructor last name must not be blank."
            );
        }
    }

    /**
     * Prevents personal information from appearing in logs.
     */
    @Override
    public String toString() {

        return "InstructorSummaryResponse[redacted]";
    }
}