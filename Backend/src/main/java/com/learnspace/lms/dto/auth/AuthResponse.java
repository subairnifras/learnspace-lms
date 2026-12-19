package com.learnspace.lms.dto.auth;

import java.util.Objects;

/**
 * Response returned after successful authentication.
 *
 * Contains the signed JWT access token, token metadata
 * and safe authenticated user information.
 */
public record AuthResponse(

        String accessToken,

        String tokenType,

        long expiresIn,

        UserResponse user

) {

    private static final String BEARER_TOKEN_TYPE = "Bearer";

    /**
     * Validate authentication response invariants.
     */
    public AuthResponse {

        if (accessToken == null || accessToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Access token must not be empty"
            );
        }

        if (!BEARER_TOKEN_TYPE.equals(tokenType)) {

            throw new IllegalArgumentException(
                    "Unsupported token type"
            );
        }

        if (expiresIn <= 0) {

            throw new IllegalArgumentException(
                    "Token expiration must be positive"
            );
        }

        Objects.requireNonNull(
                user,
                "Authenticated user must not be null"
        );
    }

    /**
     * Convenience constructor for Bearer authentication.
     *
     * expiresIn is measured in seconds.
     */
    public AuthResponse(
            String accessToken,
            long expiresIn,
            UserResponse user) {

        this(
                accessToken,
                BEARER_TOKEN_TYPE,
                expiresIn,
                user
        );
    }

    /**
     * Prevent accidental JWT access token exposure
     * through generated record logging.
     */
    @Override
    public String toString() {

        return "AuthResponse[REDACTED]";
    }
}