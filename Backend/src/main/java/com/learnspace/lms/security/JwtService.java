package com.learnspace.lms.security;

import com.learnspace.lms.enums.RoleName;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Handles JWT access token generation for LearnSpace LMS.
 *
 * Uses HS256 signing through Spring Security's
 * OAuth2 JOSE infrastructure.
 */
@Service
public class JwtService {

    private static final Duration MIN_TOKEN_LIFETIME =
            Duration.ofMinutes(1);

    private static final Duration MAX_TOKEN_LIFETIME =
            Duration.ofMinutes(60);

    private final JwtEncoder jwtEncoder;

    private final String issuer;

    private final String audience;

    private final Duration accessTokenTtl;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public JwtService(
            JwtEncoder jwtEncoder,

            @Value("${learnspace.security.jwt.issuer}")
            String issuer,

            @Value("${learnspace.security.jwt.audience}")
            String audience,

            @Value("${learnspace.security.jwt.access-token-ttl}")
            Duration accessTokenTtl
    ) {

        this.jwtEncoder = Objects.requireNonNull(
                jwtEncoder,
                "JWT encoder is required"
        );

        this.issuer = Objects.requireNonNull(
                issuer,
                "JWT issuer is required"
        );

        this.audience = Objects.requireNonNull(
                audience,
                "JWT audience is required"
        );

        this.accessTokenTtl = Objects.requireNonNull(
                accessTokenTtl,
                "JWT access token lifetime is required"
        );

        if (issuer.isBlank() || audience.isBlank()) {

            throw new IllegalArgumentException(
                    "JWT issuer and audience must not be blank"
            );
        }

        // Restrict access token lifetime to 1–60 minutes.

        if (accessTokenTtl.compareTo(MIN_TOKEN_LIFETIME) < 0
                || accessTokenTtl.compareTo(MAX_TOKEN_LIFETIME) > 0) {

            throw new IllegalArgumentException(
                    "JWT lifetime must be between 1 and 60 minutes"
            );
        }

        // Ensure expiresIn can accurately represent the lifetime.

        if (accessTokenTtl.getNano() != 0) {

            throw new IllegalArgumentException(
                    "JWT lifetime must use whole seconds"
            );
        }
    }

    // ==========================================
    // ACCESS TOKEN GENERATION
    // ==========================================

    /**
     * Generates an access token for an authenticated user.
     *
     * Each token receives a unique identifier.
     * Personal information and credentials are excluded.
     */

    public String generateAccessToken(
            CustomUserDetails user
    ) {

        Objects.requireNonNull(
                user,
                "Authenticated user is required"
        );

        // Reject unavailable user accounts.

        if (!user.isEnabled()
                || !user.isAccountNonLocked()
                || !user.isAccountNonExpired()
                || !user.isCredentialsNonExpired()) {

            throw new IllegalArgumentException(
                    "Unavailable users cannot receive access tokens"
            );
        }

        // Generate token timestamps.

        Instant issuedAt = Instant.now();

        Instant expiresAt = issuedAt.plus(accessTokenTtl);

        // Generate a unique token identifier.

        String tokenId = UUID.randomUUID().toString();

        // Include role information at the time of issuance.

        List<String> roles = user.getRoles()
                .stream()
                .map(RoleName::name)
                .sorted()
                .toList();

        // Build JWT claims.

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(issuer)

                .subject(
                        user.getId().toString()
                )

                .audience(
                        List.of(audience)
                )

                .issuedAt(issuedAt)

                .expiresAt(expiresAt)

                .id(tokenId)

                .claim(
                        "roles",
                        roles
                )

                .build();

        // Configure HS256 signing.

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        // Sign and return the access token.

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }

    // ==========================================
    // ACCESS TOKEN LIFETIME
    // ==========================================

    /**
     * Returns the configured access token lifetime.
     */

    public Duration getAccessTokenTtl() {

        return accessTokenTtl;
    }
}