package com.learnspace.lms.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.time.Duration;
import java.time.Instant;

import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * JWT encoder and decoder configuration.
 *
 * Uses HS256 with a securely configured
 * 256-bit secret key.
 */
@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    private static final int SECRET_KEY_LENGTH = 32;

    private static final String HMAC_ALGORITHM =
            "HmacSHA256";

    private static final Duration MAX_CLOCK_SKEW =
            Duration.ofSeconds(60);

    private static final Duration MAX_TOKEN_LIFETIME =
            Duration.ofMinutes(60);

    private final SecretKey secretKey;

    private final String issuer;

    private final String audience;

    private final Duration clockSkew;

    public JwtConfig(
            @Value("${learnspace.security.jwt.secret}")
            String secret,

            @Value("${learnspace.security.jwt.issuer}")
            String issuer,

            @Value("${learnspace.security.jwt.audience}")
            String audience,

            @Value("${learnspace.security.jwt.clock-skew}")
            Duration clockSkew
    ) {

        Objects.requireNonNull(
                secret,
                "JWT secret is required"
        );

        if (secret.isBlank()) {

            throw new IllegalArgumentException(
                    "JWT secret must not be blank"
            );
        }

        byte[] keyBytes;

        try {

            keyBytes = Base64.getDecoder().decode(secret);

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "JWT secret must be valid Base64"
            );
        }

        try {

            if (keyBytes.length != SECRET_KEY_LENGTH) {

                throw new IllegalArgumentException(
                        "JWT secret must contain exactly 256 bits"
                );
            }

            this.secretKey = new SecretKeySpec(
                    keyBytes,
                    HMAC_ALGORITHM
            );

        } finally {

            // Clear the temporary decoded key array.

            Arrays.fill(keyBytes, (byte) 0);
        }

        this.issuer = Objects.requireNonNull(
                issuer,
                "JWT issuer is required"
        );

        this.audience = Objects.requireNonNull(
                audience,
                "JWT audience is required"
        );

        this.clockSkew = Objects.requireNonNull(
                clockSkew,
                "JWT clock skew is required"
        );

        if (issuer.isBlank() || audience.isBlank()) {

            throw new IllegalArgumentException(
                    "JWT issuer and audience must not be blank"
            );
        }

        // Restrict clock skew to 0–60 seconds.

        if (clockSkew.isNegative()
                || clockSkew.compareTo(MAX_CLOCK_SKEW) > 0) {

            throw new IllegalArgumentException(
                    "JWT clock skew must be between 0 and 60 seconds"
            );
        }
    }

    // ==========================================
    // JWT ENCODER
    // ==========================================

    /**
     * Creates the JWT encoder.
     */

    @Bean
    public JwtEncoder jwtEncoder() {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey)
        );
    }

    // ==========================================
    // JWT DECODER
    // ==========================================

    /**
     * Creates the JWT decoder with signature
     * and claim validation.
     */

    @Bean
    public JwtDecoder jwtDecoder() {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder
                        .withSecretKey(secretKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        OAuth2TokenValidator<Jwt> issuerValidator =
                new JwtIssuerValidator(issuer);

        OAuth2TokenValidator<Jwt> timestampValidator =
                new JwtTimestampValidator(clockSkew);

        OAuth2TokenValidator<Jwt> audienceValidator =
                this::validateAudience;

        OAuth2TokenValidator<Jwt> requiredClaimsValidator =
                this::validateRequiredClaims;

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        requiredClaimsValidator,
                        issuerValidator,
                        timestampValidator,
                        audienceValidator
                )
        );

        return decoder;
    }

    // ==========================================
    // AUDIENCE VALIDATION
    // ==========================================

    private OAuth2TokenValidatorResult validateAudience(
            Jwt jwt
    ) {

        List<String> audiences = jwt.getAudience();

        if (audiences == null
                || !audiences.contains(audience)) {

            return invalidToken(
                    "Required JWT audience is missing"
            );
        }

        return OAuth2TokenValidatorResult.success();
    }

    // ==========================================
    // REQUIRED CLAIM VALIDATION
    // ==========================================

    private OAuth2TokenValidatorResult validateRequiredClaims(
            Jwt jwt
    ) {

        String subject = jwt.getSubject();

        String tokenId = jwt.getId();

        Instant issuedAt = jwt.getIssuedAt();

        Instant expiresAt = jwt.getExpiresAt();

        Instant notBefore = jwt.getNotBefore();

        // Validate the immutable user identifier.

        if (subject == null || subject.isBlank()) {

            return invalidToken(
                    "JWT subject is required"
            );
        }

        try {

            long userId = Long.parseLong(subject);

            if (userId <= 0
                    || !Long.toString(userId).equals(subject)) {

                return invalidToken(
                        "JWT subject must be a positive user ID"
                );
            }

        } catch (NumberFormatException exception) {

            return invalidToken(
                    "JWT subject must be a valid user ID"
            );
        }

        // Require a valid JWT identifier.

        if (tokenId == null || tokenId.isBlank()) {

            return invalidToken(
                    "JWT identifier is required"
            );
        }

        try {

            UUID parsedId = UUID.fromString(tokenId);

            if (!parsedId.toString().equals(tokenId)
                    || parsedId.version() != 4
                    || parsedId.variant() != 2) {

                return invalidToken(
                        "JWT identifier must be a valid random UUID"
                );
            }

        } catch (IllegalArgumentException exception) {

            return invalidToken(
                    "JWT identifier is invalid"
            );
        }

        // Require the issued-at timestamp.

        if (issuedAt == null) {

            return invalidToken(
                    "JWT issued-at claim is required"
            );
        }

        // Require the expiration timestamp.

        if (expiresAt == null) {

            return invalidToken(
                    "JWT expiration claim is required"
            );
        }

        // Expiration must occur after issuance.

        if (!expiresAt.isAfter(issuedAt)) {

            return invalidToken(
                    "JWT expiration must be after issuance"
            );
        }

        // Reject excessive token lifetimes.

        Duration tokenLifetime = Duration.between(
                issuedAt,
                expiresAt
        );

        if (tokenLifetime.compareTo(MAX_TOKEN_LIFETIME) > 0) {

            return invalidToken(
                    "JWT lifetime exceeds the maximum allowed duration"
            );
        }

        // Reject tokens issued too far in the future.

        Instant latestAllowedIssuedAt =
                Instant.now().plus(clockSkew);

        if (issuedAt.isAfter(latestAllowedIssuedAt)) {

            return invalidToken(
                    "JWT issued-at timestamp is invalid"
            );
        }

        // Validate the optional not-before timestamp.

        if (notBefore != null
                && !notBefore.isBefore(expiresAt)) {

            return invalidToken(
                    "JWT not-before timestamp is invalid"
            );
        }

        return OAuth2TokenValidatorResult.success();
    }

    // ==========================================
    // VALIDATION ERROR
    // ==========================================

    private OAuth2TokenValidatorResult invalidToken(
            String description
    ) {

        OAuth2Error error = new OAuth2Error(
                "invalid_token",
                description,
                null
        );

        return OAuth2TokenValidatorResult.failure(error);
    }
}