package com.learnspace.lms.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

/**
 * Validates password length without modifying the
 * original password supplied by the user.
 *
 * Enforces the BCrypt maximum password size of
 * 72 UTF-8 bytes.
 */
public class PasswordValidator
        implements ConstraintValidator<ValidPassword, String> {

    private static final int BCRYPT_MAX_BYTES = 72;

    private int minCodePoints;
    private int maxBytes;

    @Override
    public void initialize(ValidPassword annotation) {

        this.minCodePoints = annotation.minCodePoints();
        this.maxBytes = annotation.maxBytes();

        if (minCodePoints < 1) {
            throw new IllegalArgumentException(
                    "Minimum password length must be at least 1"
            );
        }

        if (maxBytes < minCodePoints
                || maxBytes > BCRYPT_MAX_BYTES) {

            throw new IllegalArgumentException(
                    "Invalid maximum password byte length"
            );
        }
    }

    @Override
    public boolean isValid(
            String password,
            ConstraintValidatorContext context) {

        // Null values are handled by @NotNull or @NotEmpty.
        if (password == null) {
            return true;
        }

        // Reject empty passwords and obviously oversized input.
        if (password.isEmpty() || password.length() > maxBytes) {
            return false;
        }

        // Reject malformed Unicode input.
        if (!StandardCharsets.UTF_8.newEncoder()
                .canEncode(password)) {

            return false;
        }

        // Count Unicode code points rather than UTF-16 units.
        int codePointCount = password.codePointCount(
                0,
                password.length()
        );

        if (codePointCount < minCodePoints) {
            return false;
        }

        // Enforce the BCrypt UTF-8 byte limit.
        int byteLength = password
                .getBytes(StandardCharsets.UTF_8)
                .length;

        return byteLength <= maxBytes;
    }
}