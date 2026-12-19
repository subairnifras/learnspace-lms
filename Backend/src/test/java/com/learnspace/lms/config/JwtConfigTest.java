package com.learnspace.lms.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {

    private static final String ISSUER =
            "learnspace-lms-test";

    private static final String AUDIENCE =
            "learnspace-api-test";

    private static final Duration CLOCK_SKEW =
            Duration.ofSeconds(30);

    private static final String SECRET =
            createSecret(32, (byte) 11);

    private JwtEncoder encoder;

    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {

        JwtConfig config = new JwtConfig(
                SECRET,
                ISSUER,
                AUDIENCE,
                CLOCK_SKEW
        );

        encoder = config.jwtEncoder();

        decoder = config.jwtDecoder();
    }

    // ==========================================
    // SECRET KEY VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-CFG-001: Accept valid 256-bit secret")
    void acceptsValidSecret() {

        JwtConfig config = assertDoesNotThrow(
                () -> new JwtConfig(
                        SECRET,
                        ISSUER,
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );

        assertNotNull(config.jwtEncoder());

        assertNotNull(config.jwtDecoder());
    }

    @Test
    @DisplayName("JWT-CFG-002: Reject null secret")
    void rejectsNullSecret() {

        assertThrows(
                NullPointerException.class,
                () -> new JwtConfig(
                        null,
                        ISSUER,
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-003: Reject blank secret")
    void rejectsBlankSecret() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        " ",
                        ISSUER,
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-004: Reject invalid Base64 secret")
    void rejectsInvalidBase64Secret() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        "invalid!!!base64",
                        ISSUER,
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-005: Reject undersized secret")
    void rejectsUndersizedSecret() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        createSecret(31, (byte) 11),
                        ISSUER,
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-006: Reject oversized secret")
    void rejectsOversizedSecret() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        createSecret(33, (byte) 11),
                        ISSUER,
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );
    }

    // ==========================================
    // CONFIGURATION VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-CFG-007: Reject blank issuer")
    void rejectsBlankIssuer() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        SECRET,
                        " ",
                        AUDIENCE,
                        CLOCK_SKEW
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-008: Reject blank audience")
    void rejectsBlankAudience() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        SECRET,
                        ISSUER,
                        " ",
                        CLOCK_SKEW
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-009: Reject negative clock skew")
    void rejectsNegativeClockSkew() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        SECRET,
                        ISSUER,
                        AUDIENCE,
                        Duration.ofSeconds(-1)
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-010: Reject excessive clock skew")
    void rejectsExcessiveClockSkew() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtConfig(
                        SECRET,
                        ISSUER,
                        AUDIENCE,
                        Duration.ofSeconds(61)
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-011: Accept zero clock skew")
    void acceptsZeroClockSkew() {

        assertDoesNotThrow(
                () -> new JwtConfig(
                        SECRET,
                        ISSUER,
                        AUDIENCE,
                        Duration.ZERO
                )
        );
    }

    @Test
    @DisplayName("JWT-CFG-012: Accept maximum clock skew")
    void acceptsMaximumClockSkew() {

        assertDoesNotThrow(
                () -> new JwtConfig(
                        SECRET,
                        ISSUER,
                        AUDIENCE,
                        Duration.ofSeconds(60)
                )
        );
    }

    // ==========================================
    // SIGNATURE AND CLAIM VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-CFG-013: Encode and decode valid JWT")
    void encodesAndDecodesValidJwt() {

        String token = sign(validClaims().build());

        Jwt jwt = decoder.decode(token);

        assertNotNull(jwt);

        assertEquals("1", jwt.getSubject());

        assertEquals(
                ISSUER,
                jwt.getClaimAsString("iss")
        );

        assertEquals(
                List.of(AUDIENCE),
                jwt.getAudience()
        );

        assertNotNull(jwt.getId());

        assertEquals(
                4,
                UUID.fromString(jwt.getId()).version()
        );

        assertEquals(
                Duration.ofMinutes(15),
                Duration.between(
                        jwt.getIssuedAt(),
                        jwt.getExpiresAt()
                )
        );

        assertEquals(
                "HS256",
                jwt.getHeaders().get("alg")
        );
    }

    @Test
    @DisplayName("JWT-CFG-014: Reject incorrect signing key")
    void rejectsIncorrectSigningKey() {

        JwtConfig differentConfig = new JwtConfig(
                createSecret(32, (byte) 22),
                ISSUER,
                AUDIENCE,
                CLOCK_SKEW
        );

        String token = sign(validClaims().build());

        assertThrows(
                JwtException.class,
                () -> differentConfig.jwtDecoder().decode(token)
        );
    }

    @Test
    @DisplayName("JWT-CFG-015: Reject incorrect issuer")
    void rejectsIncorrectIssuer() {

        String token = sign(
                validClaims()
                        .issuer("incorrect-issuer")
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-016: Reject incorrect audience")
    void rejectsIncorrectAudience() {

        String token = sign(
                validClaims()
                        .audience(List.of("incorrect-audience"))
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-017: Reject expired JWT")
    void rejectsExpiredJwt() {

        Instant now = currentTime();

        String token = sign(
                validClaims()
                        .issuedAt(now.minusSeconds(900))
                        .expiresAt(now.minusSeconds(120))
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-018: Reject future issuance timestamp")
    void rejectsFutureIssuance() {

        Instant now = currentTime();

        String token = sign(
                validClaims()
                        .issuedAt(now.plusSeconds(120))
                        .expiresAt(now.plusSeconds(1020))
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-019: Reject missing JWT identifier")
    void rejectsMissingJwtIdentifier() {

        JwtClaimsSet claims = validClaims()
                .claims(values -> values.remove("jti"))
                .build();

        assertRejected(sign(claims));
    }

    @Test
    @DisplayName("JWT-CFG-020: Reject malformed JWT identifier")
    void rejectsMalformedJwtIdentifier() {

        String token = sign(
                validClaims()
                        .id("invalid-token-id")
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-021: Reject invalid UUID version")
    void rejectsInvalidUuidVersion() {

        String token = sign(
                validClaims()
                        .id("00000000-0000-1000-8000-000000000001")
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-022: Reject invalid user identifier")
    void rejectsInvalidUserIdentifier() {

        List<String> invalidSubjects = List.of(
                "0",
                "-1",
                "01",
                "+1",
                "invalid",
                "9223372036854775808"
        );

        for (String subject : invalidSubjects) {

            String token = sign(
                    validClaims()
                            .subject(subject)
                            .build()
            );

            assertRejected(token);
        }
    }

    @Test
    @DisplayName("JWT-CFG-023: Reject excessive token lifetime")
    void rejectsExcessiveTokenLifetime() {

        Instant now = currentTime();

        String token = sign(
                validClaims()
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(3601))
                        .build()
        );

        assertRejected(token);
    }

    @Test
    @DisplayName("JWT-CFG-024: Reject missing expiration")
    void rejectsMissingExpiration() {

        JwtClaimsSet claims = validClaims()
                .claims(values -> values.remove("exp"))
                .build();

        assertRejected(sign(claims));
    }

    @Test
    @DisplayName("JWT-CFG-025: Reject missing issuance timestamp")
    void rejectsMissingIssuanceTimestamp() {

        JwtClaimsSet claims = validClaims()
                .claims(values -> values.remove("iat"))
                .build();

        assertRejected(sign(claims));
    }

    @Test
    @DisplayName("JWT-CFG-026: Reject future not-before timestamp")
    void rejectsFutureNotBeforeTimestamp() {

        Instant now = currentTime();

        String token = sign(
                validClaims()
                        .notBefore(now.plusSeconds(120))
                        .build()
        );

        assertRejected(token);
    }

    // ==========================================
    // TEST DATA HELPERS
    // ==========================================

    private JwtClaimsSet.Builder validClaims() {

        Instant now = currentTime();

        return JwtClaimsSet.builder()

                .issuer(ISSUER)

                .subject("1")

                .audience(List.of(AUDIENCE))

                .issuedAt(now)

                .expiresAt(now.plusSeconds(900))

                .id(UUID.randomUUID().toString())

                .claim("roles", List.of("STUDENT"));
    }

    private String sign(JwtClaimsSet claims) {

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }

    private void assertRejected(String token) {

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    private static Instant currentTime() {

        return Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);
    }

    private static String createSecret(
            int length,
            byte value
    ) {

        byte[] bytes = new byte[length];

        Arrays.fill(bytes, value);

        return Base64.getEncoder()
                .encodeToString(bytes);
    }
}