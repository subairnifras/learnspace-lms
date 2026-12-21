package com.learnspace.lms.security;

import com.learnspace.lms.config.JwtConfig;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;

import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests JWT access token generation and
 * security configuration requirements.
 *
 * Uses real HS256 signing and decoding.
 * No database connection is required.
 */
class JwtServiceTest {

    private static final String ISSUER =
            "learnspace-lms-test";

    private static final String AUDIENCE =
            "learnspace-api-test";

    private static final String EMAIL =
            "student@example.com";

    private static final String PASSWORD_HASH =
            "$2b$12$exampleEncodedPasswordHash";

    private static final Duration TOKEN_TTL =
            Duration.ofMinutes(15);

    private static final Duration CLOCK_SKEW =
            Duration.ofSeconds(30);

    private static final String SECRET =
            createTestSecret();

    private JwtEncoder encoder;

    private JwtDecoder decoder;

    private JwtService jwtService;

    private CustomUserDetails principal;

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

        jwtService = new JwtService(
                encoder,
                ISSUER,
                AUDIENCE,
                TOKEN_TTL
        );

        principal = createPrincipal(
                true,
                Set.of(RoleName.STUDENT)
        );
    }

    // ==========================================
    // CONFIGURATION VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-001: Accept valid configuration")
    void acceptsValidConfiguration() {

        JwtService service = assertDoesNotThrow(
                () -> new JwtService(
                        encoder,
                        ISSUER,
                        AUDIENCE,
                        TOKEN_TTL
                )
        );

        assertNotNull(service);

        assertEquals(
                TOKEN_TTL,
                service.getAccessTokenTtl()
        );
    }

    @Test
    @DisplayName("JWT-SVC-002: Reject null JWT encoder")
    void rejectsNullEncoder() {

        assertThrows(
                NullPointerException.class,
                () -> new JwtService(
                        null,
                        ISSUER,
                        AUDIENCE,
                        TOKEN_TTL
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-003: Reject null issuer")
    void rejectsNullIssuer() {

        assertThrows(
                NullPointerException.class,
                () -> new JwtService(
                        encoder,
                        null,
                        AUDIENCE,
                        TOKEN_TTL
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-004: Reject blank issuer")
    void rejectsBlankIssuer() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService(
                        encoder,
                        " ",
                        AUDIENCE,
                        TOKEN_TTL
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-005: Reject null audience")
    void rejectsNullAudience() {

        assertThrows(
                NullPointerException.class,
                () -> new JwtService(
                        encoder,
                        ISSUER,
                        null,
                        TOKEN_TTL
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-006: Reject blank audience")
    void rejectsBlankAudience() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService(
                        encoder,
                        ISSUER,
                        " ",
                        TOKEN_TTL
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-007: Reject null token lifetime")
    void rejectsNullTokenLifetime() {

        assertThrows(
                NullPointerException.class,
                () -> new JwtService(
                        encoder,
                        ISSUER,
                        AUDIENCE,
                        null
                )
        );
    }

    // ==========================================
    // TOKEN LIFETIME VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-008: Reject zero token lifetime")
    void rejectsZeroTokenLifetime() {

        assertInvalidLifetime(Duration.ZERO);
    }

    @Test
    @DisplayName("JWT-SVC-009: Reject negative token lifetime")
    void r9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8() {

        assertInvalidLifetime(
                Duration.ofSeconds(-1)
        );
    }

    @Test
    @DisplayName("JWT-SVC-010: Reject lifetime below 60 seconds")
    void rejectsShortTokenLifetime() {

        assertInvalidLifetime(
                Duration.ofSeconds(59)
        );
    }

    @Test
    @DisplayName("JWT-SVC-011: Reject lifetime above 60 minutes")
    void rejectsLongTokenLifetime() {

        assertInvalidLifetime(
                Duration.ofSeconds(3601)
        );
    }

    @Test
    @DisplayName("JWT-SVC-012: Accept minimum token lifetime")
    void acceptsMinimumTokenLifetime() {

        Duration minimumLifetime =
                Duration.ofMinutes(1);

        JwtService service = assertDoesNotThrow(
                () -> createService(minimumLifetime)
        );

        assertEquals(
                minimumLifetime,
                service.getAccessTokenTtl()
        );

        Jwt jwt = decoder.decode(
                service.generateAccessToken(principal)
        );

        assertEquals(
                minimumLifetime,
                Duration.between(
                        jwt.getIssuedAt(),
                        jwt.getExpiresAt()
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-013: Accept maximum token lifetime")
    void acceptsMaximumTokenLifetime() {

        Duration maximumLifetime =
                Duration.ofMinutes(60);

        JwtService service = assertDoesNotThrow(
                () -> createService(maximumLifetime)
        );

        assertEquals(
                maximumLifetime,
                service.getAccessTokenTtl()
        );

        Jwt jwt = decoder.decode(
                service.generateAccessToken(principal)
        );

        assertEquals(
                maximumLifetime,
                Duration.between(
                        jwt.getIssuedAt(),
                        jwt.getExpiresAt()
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-014: Reject fractional-second lifetime")
    void rejectsFractionalTokenLifetime() {

        assertInvalidLifetime(
                Duration.ofMillis(60500)
        );
    }

    // ==========================================
    // TOKEN GENERATION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-015: Generate a valid signed JWT")
    void generatesValidSignedJwt() {

        String token =
                jwtService.generateAccessToken(principal);

        assertNotNull(token);

        assertFalse(token.isBlank());

        assertEquals(
                3,
                token.split("\\.", -1).length
        );

        Jwt jwt = assertDoesNotThrow(
                () -> decoder.decode(token)
        );

        assertNotNull(jwt);

        assertEquals(
                token,
                jwt.getTokenValue()
        );
    }

    @Test
    @DisplayName("JWT-SVC-016: Verify HS256 signing algorithm")
    void usesHs256SigningAlgorithm() {

        Jwt jwt = generateAndDecode(principal);

        assertEquals(
                "HS256",
                jwt.getHeaders().get("alg")
        );
    }

    @Test
    @DisplayName("JWT-SVC-017: Verify issuer and audience")
    void containsCorrectIssuerAndAudience() {

        Jwt jwt = generateAndDecode(principal);

        assertEquals(
                ISSUER,
                jwt.getClaimAsString("iss")
        );

        assertEquals(
                List.of(AUDIENCE),
                jwt.getAudience()
        );
    }

    @Test
    @DisplayName("JWT-SVC-018: Verify immutable user ID")
    void containsCorrectUserId() {

        Jwt jwt = generateAndDecode(principal);

        assertEquals(
                principal.getId().toString(),
                jwt.getSubject()
        );

        assertEquals(
                "1",
                jwt.getSubject()
        );

        assertNotEquals(
                EMAIL,
                jwt.getSubject()
        );
    }

    @Test
    @DisplayName("JWT-SVC-019: Verify token timestamps")
    void containsCorrectTokenTimestamps() {

        Instant beforeGeneration = Instant.now();

        Jwt jwt = generateAndDecode(principal);

        Instant afterGeneration = Instant.now();

        Instant issuedAt = jwt.getIssuedAt();

        Instant expiresAt = jwt.getExpiresAt();

        assertNotNull(issuedAt);

        assertNotNull(expiresAt);

        assertTrue(
                expiresAt.isAfter(issuedAt)
        );

        assertEquals(
                TOKEN_TTL,
                Duration.between(
                        issuedAt,
                        expiresAt
                )
        );

        // Allow for JWT timestamp precision.

        assertFalse(
                issuedAt.isBefore(
                        beforeGeneration.minusSeconds(1)
                )
        );

        assertFalse(
                issuedAt.isAfter(afterGeneration)
        );
    }

    // ==========================================
    // JWT IDENTIFIER VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-020: Generate unique UUID token identifiers")
    void generatesUniqueTokenIdentifiers() {

        Jwt firstToken =
                generateAndDecode(principal);

        Jwt secondToken =
                generateAndDecode(principal);

        String firstId = firstToken.getId();

        String secondId = secondToken.getId();

        assertNotNull(firstId);

        assertNotNull(secondId);

        assertNotEquals(firstId, secondId);

        UUID firstUuid =
                UUID.fromString(firstId);

        UUID secondUuid =
                UUID.fromString(secondId);

        assertEquals(
                4,
                firstUuid.version()
        );

        assertEquals(
                4,
                secondUuid.version()
        );

        assertEquals(
                2,
                firstUuid.variant()
        );

        assertEquals(
                2,
                secondUuid.variant()
        );

        assertEquals(
                firstUuid.toString(),
                firstId
        );

        assertEquals(
                secondUuid.toString(),
                secondId
        );

        assertNotEquals(
                firstToken.getTokenValue(),
                secondToken.getTokenValue()
        );
    }

    // ==========================================
    // ROLE CLAIM VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-021: Verify sorted role claims")
    void containsSortedRoleClaims() {

        CustomUserDetails multiRolePrincipal =
                createPrincipal(
                        true,
                        Set.of(
                                RoleName.STUDENT,
                                RoleName.ADMIN,
                                RoleName.INSTRUCTOR
                        )
                );

        Jwt jwt =
                generateAndDecode(multiRolePrincipal);

        assertEquals(
                List.of(
                        "ADMIN",
                        "INSTRUCTOR",
                        "STUDENT"
                ),
                jwt.getClaimAsStringList("roles")
        );
    }

    // ==========================================
    // SENSITIVE DATA PROTECTION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-022: Exclude email and personal information")
    void excludesPersonalInformation() {

        Jwt jwt = generateAndDecode(principal);

        assertFalse(
                jwt.hasClaim("email")
        );

        assertFalse(
                jwt.hasClaim("firstName")
        );

        assertFalse(
                jwt.hasClaim("lastName")
        );

        assertFalse(
                jwt.hasClaim("username")
        );

        assertFalse(
                jwt.hasClaim("name")
        );

        assertFalse(
                jwt.hasClaim("profileImageUrl")
        );

        assertFalse(
                jwt.getClaims()
                        .toString()
                        .contains(EMAIL)
        );

        // Verify that only the intended claims exist.

        assertEquals(
                Set.of(
                        "iss",
                        "sub",
                        "aud",
                        "iat",
                        "exp",
                        "jti",
                        "roles"
                ),
                jwt.getClaims().keySet()
        );
    }

    @Test
    @DisplayName("JWT-SVC-023: Exclude passwords and password hashes")
    void excludesCredentials() {

        Jwt jwt = generateAndDecode(principal);

        assertFalse(
                jwt.hasClaim("password")
        );

        assertFalse(
                jwt.hasClaim("passwordHash")
        );

        assertFalse(
                jwt.hasClaim("credentials")
        );

        assertFalse(
                jwt.getClaims()
                        .toString()
                        .contains(PASSWORD_HASH)
        );
    }

    // ==========================================
    // ACCOUNT STATUS VALIDATION
    // ==========================================

    @Test
    @DisplayName("JWT-SVC-024: Reject inactive user accounts")
    void rejectsInactiveUser() {

        CustomUserDetails inactivePrincipal =
                createPrincipal(
                        false,
                        Set.of(RoleName.STUDENT)
                );

        assertFalse(
                inactivePrincipal.isEnabled()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> jwtService.generateAccessToken(
                        inactivePrincipal
                )
        );
    }

    @Test
    @DisplayName("JWT-SVC-025: Reject null user principal")
    void rejectsNullPrincipal() {

        assertThrows(
                NullPointerException.class,
                () -> jwtService.generateAccessToken(null)
        );
    }

    // ==========================================
    // TEST DATA HELPERS
    // ==========================================

    private JwtService createService(
            Duration lifetime
    ) {

        return new JwtService(
                encoder,
                ISSUER,
                AUDIENCE,
                lifetime
        );
    }

    private void assertInvalidLifetime(
            Duration lifetime
    ) {

        assertThrows(
                IllegalArgumentException.class,
                () -> createService(lifetime)
        );
    }

    private Jwt generateAndDecode(
            CustomUserDetails user
    ) {

        String token =
                jwtService.generateAccessToken(user);

        return decoder.decode(token);
    }

    private CustomUserDetails createPrincipal(
            boolean active,
            Set<RoleName> roles
    ) {

        User user = new User(
                "Test",
                "Student",
                EMAIL,
                PASSWORD_HASH
        );

        user.setActive(active);

        ReflectionTestUtils.setField(
                user,
                "id",
                1L
        );

        return new CustomUserDetails(
                user,
                roles
        );
    }

    private static String createTestSecret() {

        byte[] keyBytes = new byte[32];

        Arrays.fill(
                keyBytes,
                (byte) 33
        );

        return Base64.getEncoder()
                .encodeToString(keyBytes);
    }
}