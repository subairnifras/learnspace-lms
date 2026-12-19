package com.learnspace.lms.security;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.repository.UserRepository;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwsHeader;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.flyway.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.flyway.user=${TEST_DB_USERNAME:learnspace_user}",
        "spring.flyway.password=${TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.clean-disabled=true"
})
@ActiveProfiles("test")
@Transactional
@Rollback
class ErrorResponseIntegrationTest {

    private static final String REGISTER =
            "/api/v1/auth/register";

    private static final String LOGIN =
            "/api/v1/auth/login";

    private static final String ME =
            "/api/v1/auth/me";

    private static final String DENIED =
            "/api/v1/admin/users";

    private static final String PASSWORD =
            "LearnSpace-Test-2026!";

    private static final String WRONG_PASSWORD =
            "Incorrect-Test-Password-2026!";

    private static final String SECRET =
            "internal-sensitive-test-value";

    private static final String ISSUER =
            "learnspace-lms-test";

    private static final String AUDIENCE =
            "learnspace-api-test";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private MockMvc mockMvc;

    private JsonMapper mapper;

    @BeforeEach
    void setUp() {

        String databaseName =
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                );

        assertEquals(
                "learnspace_lms_test",
                databaseName,
                "Integration tests must use the test database"
        );

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(
                        SecurityMockMvcConfigurers.springSecurity()
                )
                .build();

        mapper = JsonMapper.builder().build();
    }

    // ==========================================
    // 400 - Invalid request tests
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-001: Invalid registration fields return 400")
    void invalidRegistration() throws Exception {

        String email = uniqueEmail();

        String json = """
                {
                    "firstName": "",
                    "lastName": "",
                    "email": "%s",
                    "password": "short"
                }
                """.formatted(email);

        MvcResult result = expectError(
                mockMvc.perform(
                        post(REGISTER)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(json)
                ),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed",
                REGISTER
        );

        JsonNode errors =
                readBody(result).get("fieldErrors");

        assertTrue(errors.isArray());

        assertTrue(errors.size() >= 3);

        assertFieldError(
                errors,
                "firstName",
                "This field is required"
        );

        assertFieldError(
                errors,
                "lastName",
                "This field is required"
        );

        assertFieldError(
                errors,
                "password",
                "Password does not meet the requirements"
        );

        assertFalse(
                userRepository.existsByEmail(email)
        );
    }

    @Test
    @DisplayName("HTTP-ERR-002: Invalid login fields return 400")
    void invalidLogin() throws Exception {

        String json = """
                {
                    "email": "invalid-email",
                    "password": ""
                }
                """;

        MvcResult result = expectError(
                mockMvc.perform(
                        post(LOGIN)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(json)
                ),
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed",
                LOGIN
        );

        JsonNode errors =
                readBody(result).get("fieldErrors");

        assertFieldError(
                errors,
                "email",
                "Email address is invalid"
        );

        assertFieldError(
                errors,
                "password",
                "This field is required"
        );
    }

    @Test
    @DisplayName("HTTP-ERR-003: Malformed JSON returns 400")
    void malformedJson() throws Exception {

        String json =
                "{\"email\":\"" + SECRET + "\",";

        expectError(
                mockMvc.perform(
                        post(LOGIN)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(json)
                ),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "The request body is missing or invalid",
                LOGIN
        );
    }

    @Test
    @DisplayName("HTTP-ERR-004: Missing request body returns 400")
    void missingBody() throws Exception {

        expectError(
                mockMvc.perform(
                        post(REGISTER)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                ),
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "The request body is missing or invalid",
                REGISTER
        );
    }

    // ==========================================
    // 401 - Authentication error tests
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-005: Incorrect password returns 401")
    void incorrectPassword() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        expectError(
                login(email, WRONG_PASSWORD),
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password",
                LOGIN
        );
    }

    @Test
    @DisplayName("HTTP-ERR-006: Unknown email returns 401")
    void unknownEmail() throws Exception {

        String email = uniqueEmail();

        assertFalse(
                userRepository.existsByEmail(email)
        );

        expectError(
                login(email, PASSWORD),
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password",
                LOGIN
        );
    }

    @Test
    @DisplayName("HTTP-ERR-007: Missing bearer token returns 401")
    void missingToken() throws Exception {

        MvcResult result = expectError(
                mockMvc.perform(get(ME)),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                ME
        );

        assertEquals(
                "Bearer",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    @DisplayName("HTTP-ERR-008: Invalid JWT returns 401")
    void invalidToken() throws Exception {

        MvcResult result = expectError(
                mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer invalid.jwt.token"
                                )
                ),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                ME
        );

        assertEquals(
                "Bearer error=\"invalid_token\"",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        assertFalse(
                result.getResponse()
                        .getContentAsString()
                        .contains("invalid.jwt.token")
        );
    }

    @Test
    @DisplayName("HTTP-ERR-009: Expired JWT returns 401")
    void expiredToken() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        User user = findUser(email);

        Instant now = Instant.now();

        String token = createToken(
                user.getId().toString(),
                now.minusSeconds(600),
                now.minusSeconds(120)
        );

        MvcResult result = expectError(
                mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                ),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                ME
        );

        assertEquals(
                "Bearer error=\"invalid_token\"",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        assertFalse(
                result.getResponse()
                        .getContentAsString()
                        .contains(token)
        );
    }

    // ==========================================
    // 403 - Authorization error tests
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-010: Authenticated denied endpoint returns 403")
    void deniedEndpoint() throws Exception {

        String token =
                registerAndGetToken(uniqueEmail());

        MvcResult result = expectError(
                mockMvc.perform(
                        get(DENIED)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                ),
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "You do not have permission to access this resource",
                DENIED
        );

        assertNull(
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        assertFalse(
                result.getResponse()
                        .getContentAsString()
                        .contains(token)
        );
    }

    // ==========================================
    // 409 - Duplicate registration
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-011: Duplicate email returns 409")
    void duplicateEmail() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        MvcResult result = expectError(
                mockMvc.perform(
                        post(REGISTER)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(registrationJson(email))
                ),
                HttpStatus.CONFLICT,
                "DUPLICATE_EMAIL",
                "An account with this email already exists",
                REGISTER
        );

        assertFalse(
                result.getResponse()
                        .getContentAsString()
                        .contains(email)
        );
    }

    // ==========================================
    // 415 - Unsupported media type
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-012: Unsupported media type returns 415")
    void unsupportedMedia() throws Exception {

        expectError(
                mockMvc.perform(
                        post(LOGIN)
                                .contentType(MediaType.TEXT_PLAIN)
                                .content(SECRET)
                ),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                "The request content type is not supported",
                LOGIN
        );
    }

    // ==========================================
    // Response contract tests
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-013: Error response has exactly seven fields")
    void responseShape() throws Exception {

        Instant before = Instant.now();

        MvcResult result = expectError(
                mockMvc.perform(get(ME)),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                ME
        );

        Instant after = Instant.now();

        JsonNode json = readBody(result);

        assertTrue(json.isObject());

        assertEquals(7, json.size());

        Instant timestamp = mapper.treeToValue(
                json.get("timestamp"),
                Instant.class
        );

        assertFalse(timestamp.isBefore(before));

        assertFalse(timestamp.isAfter(after));

        assertTrue(
                json.get("fieldErrors").isArray()
        );

        assertEquals(
                0,
                json.get("fieldErrors").size()
        );
    }

    @Test
    @DisplayName("HTTP-ERR-014: Query parameters are not exposed")
    void queryProtection() throws Exception {

        MvcResult result = expectError(
                mockMvc.perform(
                        get(ME)
                                .queryParam(
                                        "example",
                                        SECRET
                                )
                ),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                ME
        );

        assertEquals(
                ME,
                readBody(result).get("path").asText()
        );
    }

    // ==========================================
    // Default-deny policy tests
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-015: Anonymous unknown endpoint returns 401")
    void anonymousUnknown() throws Exception {

        String path =
                "/api/v1/nonexistent-resource";

        expectError(
                mockMvc.perform(get(path)),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                path
        );
    }

    @Test
    @DisplayName("HTTP-ERR-016: Authenticated unsupported method returns 403")
    void deniedMethod() throws Exception {

        String token =
                registerAndGetToken(uniqueEmail());

        expectError(
                mockMvc.perform(
                        delete(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                ),
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "You do not have permission to access this resource",
                ME
        );
    }

    // ==========================================
    // Database-backed account verification
    // ==========================================

    @Test
    @DisplayName("HTTP-ERR-017: Inactive account JWT returns 401")
    void inactiveAccount() throws Exception {

        String email = uniqueEmail();

        String token =
                registerAndGetToken(email);

        User user = findUser(email);

        user.setActive(false);

        userRepository.saveAndFlush(user);

        flushAndClear();

        expectError(
                mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                ),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                ME
        );
    }

    @Test
    @DisplayName("HTTP-ERR-018: Unknown account and incorrect password use identical errors")
    void credentialConsistency() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        MvcResult wrongPassword = expectError(
                login(email, WRONG_PASSWORD),
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password",
                LOGIN
        );

        MvcResult unknownAccount = expectError(
                login(uniqueEmail(), WRONG_PASSWORD),
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password",
                LOGIN
        );

        JsonNode first =
                readBody(wrongPassword);

        JsonNode second =
                readBody(unknownAccount);

        for (String field : List.of(
                "status",
                "error",
                "code",
                "message",
                "path",
                "fieldErrors"
        )) {

            assertEquals(
                    first.get(field),
                    second.get(field),
                    "Credential responses differ at: " + field
            );
        }
    }

    // ==========================================
    // Standardized error assertion helper
    // ==========================================

    private MvcResult expectError(
            ResultActions action,
            HttpStatus status,
            String code,
            String message,
            String path
    ) throws Exception {

        MvcResult result = action
                .andExpect(
                        status().is(status.value())
                )
                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.CACHE_CONTROL,
                                "no-store"
                        )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(status.value())
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(status.getReasonPhrase())
                )
                .andExpect(
                        jsonPath("$.code").value(code)
                )
                .andExpect(
                        jsonPath("$.message").value(message)
                )
                .andExpect(
                        jsonPath("$.path").value(path)
                )
                .andExpect(
                        jsonPath("$.timestamp").exists()
                )
                .andExpect(
                        jsonPath("$.fieldErrors").isArray()
                )
                .andReturn();

        JsonNode body = readBody(result);

        assertEquals(7, body.size());

        if (!"VALIDATION_ERROR".equals(code)) {

            assertEquals(
                    0,
                    body.get("fieldErrors").size()
            );
        }

        assertNoLeak(result);

        return result;
    }

    private JsonNode readBody(
            MvcResult result
    ) throws Exception {

        return mapper.readTree(
                result.getResponse()
                        .getContentAsByteArray()
        );
    }

    private void assertNoLeak(
            MvcResult result
    ) throws Exception {

        String response =
                result.getResponse().getContentAsString();

        List<String> forbidden = List.of(
                SECRET,
                PASSWORD,
                WRONG_PASSWORD,
                "passwordHash",
                "stackTrace",
                "rejectedValue",
                "accessToken",
                "java.lang.",
                "org.springframework.",
                "$2b$12$"
        );

        for (String value : forbidden) {

            assertFalse(
                    response.contains(value),
                    "Sensitive test marker found in error response"
            );
        }

        for (String header :
                result.getResponse().getHeaderNames()) {

            for (String value :
                    result.getResponse().getHeaders(header)) {

                assertFalse(value.contains(SECRET));

                assertFalse(value.contains(PASSWORD));

                assertFalse(value.contains(WRONG_PASSWORD));
            }
        }
    }

    private void assertFieldError(
            JsonNode errors,
            String field,
            String message
    ) {

        boolean found = false;

        for (JsonNode error : errors) {

            assertEquals(2, error.size());

            assertFalse(error.has("rejectedValue"));

            if (field.equals(
                    error.get("field").asText()
            ) && message.equals(
                    error.get("message").asText()
            )) {

                found = true;
            }
        }

        assertTrue(
                found,
                "Expected validation error for: " + field
        );
    }

    // ==========================================
    // Authentication helpers
    // ==========================================

    private ResultActions login(
            String email,
            String password
    ) throws Exception {

        String json = """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);

        return mockMvc.perform(
                post(LOGIN)
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(json)
        );
    }

    private String uniqueEmail() {

        return "error-integration-test-" +
                UUID.randomUUID() +
                "@example.com";
    }

    private String registrationJson(
            String email
    ) {

        return """
                {
                    "firstName": "Test",
                    "lastName": "Student",
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, PASSWORD);
    }

    private String registerAndGetToken(
            String email
    ) throws Exception {

        String response = mockMvc.perform(
                        post(REGISTER)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(registrationJson(email))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = JsonPath.read(
                response,
                "$.accessToken"
        );

        assertNotNull(token);

        assertFalse(token.isBlank());

        flushAndClear();

        return token;
    }

    private User findUser(
            String email
    ) {

        flushAndClear();

        return userRepository
                .findByEmail(email)
                .orElseThrow();
    }

    private void flushAndClear() {

        entityManager.flush();

        entityManager.clear();
    }

    // ==========================================
    // Signed JWT helper
    // ==========================================

    private String createToken(
            String subject,
            Instant issuedAt,
            Instant expiresAt
    ) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuer(ISSUER)
                .audience(List.of(AUDIENCE))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("roles", List.of("STUDENT"))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }
}