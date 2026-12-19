package com.learnspace.lms.dto.auth;

import com.learnspace.lms.validation.ValidPassword;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/**
 * Request DTO for public student registration.
 *
 * User roles and account status are assigned by
 * the backend and cannot be controlled by the client.
 */
public record RegisterRequest(

        @NotBlank(message = "First name is required")
        @Size(
                max = 100,
                message = "First name must not exceed 100 characters"
        )
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(
                max = 100,
                message = "Last name must not exceed 100 characters"
        )
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(
                max = 255,
                message = "Email must not exceed 255 characters"
        )
        String email,

        @NotEmpty(message = "Password is required")
        @ValidPassword(
                minCodePoints = 12,
                maxBytes = 72,
                message = "Password must contain at least 12 Unicode code points and must not exceed 72 UTF-8 bytes"
        )
        String password

) {

    /**
     * Normalize names and email before validation.
     * Never modify the supplied password.
     */
    public RegisterRequest {

        firstName = normalizeName(firstName);
        lastName = normalizeName(lastName);
        email = normalizeEmail(email);
    }

    private static String normalizeName(String value) {

        return value == null
                ? null
                : value.trim();
    }

    private static String normalizeEmail(String value) {

        return value == null
                ? null
                : value.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Prevent accidental exposure of registration
     * information through generated record logging.
     */
    @Override
    public String toString() {

        return "RegisterRequest[REDACTED]";
    }
}