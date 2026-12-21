package com.learnspace.lms.controller;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.repository.UserRoleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import jakarta.persistence.EntityManager;

import com.jayway.jsonpath.JsonPath;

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
class AuthControllerIntegrationTest {

    private static final String REGISTER =
            "/api/v1/auth/register";

    private static final String LOGIN =
            "/api/v1/auth/login";

    private static final String ME =
            "/api/v1/auth/me";

    private static final String PASSWORD =
            "LearnSpace-Test-2026!";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        String databaseName = jdbcTemplate.queryForObject(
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
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    // ==========================================
    // Registration integration tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-001: Student registration succeeds")
    void studentRegistrationSucceeds() throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(
                        post(REGISTER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(email))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.id").isNumber())
                .andExpect(jsonPath("$.user.firstName").value("Test"))
                .andExpect(jsonPath("$.user.lastName").value("Student"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.roles[0]").value("STUDENT"))
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                ));
    }

    @Test
    @DisplayName("AUTH-INT-002: Registration persists BCrypt password")
    void RRkUSs6V3Eu6gxjGDbGzcS99F5WyKtggsw() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        flushAndClear();

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        assertNotEquals(
                PASSWORD,
                user.getPasswordHash()
        );

        assertTrue(
                passwordEncoder.matches(
                        PASSWORD,
                        user.getPasswordHash()
                )
        );

        assertTrue(
                user.getPasswordHash().startsWith("$2b$12$")
        );

        assertTrue(user.isActive());
    }

    @Test
    @DisplayName("AUTH-INT-003: Registration assigns only STUDENT role")
    void registrationAssignsOnlyStudentRole() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        flushAndClear();

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        assertTrue(
                userRoleRepository.existsByUser_IdAndRole_Name(
                        user.getId(),
                        RoleName.STUDENT
                )
        );

        assertFalse(
                userRoleRepository.existsByUser_IdAndRole_Name(
                        user.getId(),
                        RoleName.ADMIN
                )
        );

        assertFalse(
                userRoleRepository.existsByUser_IdAndRole_Name(
                        user.getId(),
                        RoleName.INSTRUCTOR
                )
        );

        assertEquals(
                1,
                userRoleRepository.findAllByUser_Id(
                        user.getId()
                ).size()
        );
    }

    @Test
    @DisplayName("AUTH-INT-004: Registration returns a valid signed JWT")
    void registrationReturnsValidSignedJwt() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        flushAndClear();

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        Jwt jwt = jwtDecoder.decode(token);

        assertEquals(
                user.getId().toString(),
                jwt.getSubject()
        );

        assertEquals(
                "learnspace-lms-test",
                jwt.getClaimAsString("iss")
        );

        assertTrue(
                jwt.getAudience().contains("learnspace-api-test")
        );

        assertNotNull(jwt.getIssuedAt());

        assertNotNull(jwt.getExpiresAt());

        assertTrue(
                jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
        );
    }

    // ==========================================
    // Login integration tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-005: Valid credentials allow login")
    void validCredentialsAllowLogin() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        flushAndClear();

        mockMvc.perform(
                        post(LOGIN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(email, PASSWORD))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.roles[0]").value("STUDENT"))
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                ));
    }

    @Test
    @DisplayName("AUTH-INT-006: Login token authenticates current user")
    void loginTokenAuthenticatesCurrentUser() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        flushAndClear();

        String response = mockMvc.perform(
                        post(LOGIN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(email, PASSWORD))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = JsonPath.read(
                response,
                "$.accessToken"
        );

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"));
    }

    // ==========================================
    // Current user integration tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-007: Current user endpoint returns account information")
    void currentUserReturnsAccountInformation() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        flushAndClear();

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Test"))
                .andExpect(jsonPath("$.lastName").value("Student"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"))
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                ));
    }

    @Test
    @DisplayName("AUTH-INT-008: Missing JWT is rejected")
    void missingJwtIsRejected() throws Exception {

        mockMvc.perform(get(ME))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("AUTH-INT-009: Malformed JWT is rejected")
    void malformedJwtIsRejected() throws Exception {

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer invalid-token"
                                )
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("AUTH-INT-010: Modified JWT signature is rejected")
    void modifiedJwtSignatureIsRejected() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        String[] parts = token.split("\\.", -1);

        assertEquals(3, parts.length);

        assertFalse(parts[2].isEmpty());

        char replacement =
                parts[2].charAt(0) == 'A' ? 'B' : 'A';

        String modifiedSignature =
                replacement + parts[2].substring(1);

        String modifiedToken =
                parts[0] + "." +
                parts[1] + "." +
                modifiedSignature;

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + modifiedToken
                                )
                )
                .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // Account status integration tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-011: Inactive account cannot use existing JWT")
    void inactiveAccountCannotUseExistingJwt() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        flushAndClear();

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        user.setActive(false);

        userRepository.saveAndFlush(user);

        entityManager.clear();

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // Sensitive information protection
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-012: Authentication responses hide passwords")
    void authenticationResponsesHidePasswords() throws Exception {

        String email = uniqueEmail();

        String response = mockMvc.perform(
                        post(REGISTER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(registrationJson(email))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(response.contains(PASSWORD));

        String token = JsonPath.read(
                response,
                "$.accessToken"
        );

        flushAndClear();

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    // ==========================================
    // Test helpers
    // ==========================================

    private String uniqueEmail() {

        return "auth-test-" +
                UUID.randomUUID() +
                "@example.com";
    }

    private String registrationJson(String email) {

        return """
                {
                    "firstName": "Test",
                    "lastName": "Student",
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, PASSWORD);
    }

    private String loginJson(
            String email,
            String password
    ) {

        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }

    private String registerAndGetToken(
            String email
    ) throws Exception {

        String response = mockMvc.perform(
                        post(REGISTER)
                                .contentType(MediaType.APPLICATION_JSON)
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

        return token;
    }

    private void flushAndClear() {

        entityManager.flush();

        entityManager.clear();
    }
}