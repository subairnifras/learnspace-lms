package com.learnspace.lms.dto.auth;

import com.learnspace.lms.validation.ValidPassword;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/**
 * Request DTO for user authentication.
 *
 * Login validation does not enforce the registration
 * minimum password length.
 */
public record LoginRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(
                max = 255,
                message = "Email must not exceed 255 characters"
        )
        String email,

        @NotEmpty(message = "Password is required")
        @ValidPassword(
                minCodePoints = 1,
                maxBytes = 72,
                message = "Password must not exceed 72 UTF-8 bytes and must contain valid Unicode"
        )
        String password

) {

    /**
     * Normalize the email without modifying the password.
     */
    public LoginRequest {

        email = email == null
                ? null
                : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Prevent accidental exposure of login credentials.
     */
    @Override
    public String toString() {

        return "LoginRequest[REDACTED]";
    }
}