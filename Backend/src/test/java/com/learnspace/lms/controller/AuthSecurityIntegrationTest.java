package com.learnspace.lms.controller;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.enums.RoleName;

import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.repository.RoleRepository;
import com.learnspace.lms.repository.UserRoleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.http.HttpHeaders;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import jakarta.persistence.EntityManager;

import com.jayway.jsonpath.JsonPath;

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
class AuthSecurityIntegrationTest {

    private static final String REGISTER =
            "/api/v1/auth/register";

    private static final String ME =
            "/api/v1/auth/me";

    private static final String PASSWORD =
            "LearnSpace-Test-2026!";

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
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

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
                "Security tests must use the test database"
        );

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    // ==========================================
    // JWT validation tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-013: Expired JWT is rejected")
    void expiredJwtIsRejected() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        User user = findUser(email);

        Instant now = Instant.now();

        String token = createSignedToken(
                user.getId().toString(),
                ISSUER,
                AUDIENCE,
                now.minusSeconds(600),
                now.minusSeconds(120),
                List.of("STUDENT")
        );

        assertUnauthorized(token);
    }

    @Test
    @DisplayName("AUTH-INT-014: Incorrect JWT issuer is rejected")
    void incorrectJwtIssuerIsRejected() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        User user = findUser(email);

        Instant now = Instant.now();

        String token = createSignedToken(
                user.getId().toString(),
                "untrusted-issuer",
                AUDIENCE,
                now,
                now.plusSeconds(300),
                List.of("STUDENT")
        );

        assertUnauthorized(token);
    }

    @Test
    @DisplayName("AUTH-INT-015: Incorrect JWT audience is rejected")
    void incorrectJwtAudienceIsRejected() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        User user = findUser(email);

        Instant now = Instant.now();

        String token = createSignedToken(
                user.getId().toString(),
                ISSUER,
                "untrusted-audience",
                now,
                now.plusSeconds(300),
                List.of("STUDENT")
        );

        assertUnauthorized(token);
    }

    @Test
    @DisplayName("AUTH-INT-016: Future issued-at timestamp is rejected")
    void futureIssuedAtTimestampIsRejected() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        User user = findUser(email);

        Instant now = Instant.now();

        String token = createSignedToken(
                user.getId().toString(),
                ISSUER,
                AUDIENCE,
                now.plusSeconds(120),
                now.plusSeconds(600),
                List.of("STUDENT")
        );

        assertUnauthorized(token);
    }

    @Test
    @DisplayName("AUTH-INT-017: Invalid JWT subject is rejected")
    void invalidJwtSubjectIsRejected() throws Exception {

        Instant now = Instant.now();

        List<String> invalidSubjects = List.of(
                "invalid-user",
                "0",
                "-1",
                "001",
                "+1",
                "9223372036854775808"
        );

        for (String subject : invalidSubjects) {

            String token = createSignedToken(
                    subject,
                    ISSUER,
                    AUDIENCE,
                    now,
                    now.plusSeconds(300),
                    List.of("STUDENT")
            );

            assertUnauthorized(token);
        }
    }

    // ==========================================
    // Database account verification tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-018: Deleted account cannot use existing JWT")
    void deletedAccountCannotUseExistingJwt() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        User user = findUser(email);

        Long userId = user.getId();

        userRepository.delete(user);

        flushAndClear();

        assertFalse(
                userRepository.existsById(userId)
        );

        assertUnauthorized(token);
    }

    @Test
    @DisplayName("AUTH-INT-019: Existing JWT uses updated database roles")
    void existingJwtUsesUpdatedDatabaseRoles() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        User user = findUser(email);

        // Verify the original account role.

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"));

        // Remove the original role.

        List<UserRole> existingRoles =
                userRoleRepository.findAllByUser_Id(
                        user.getId()
                );

        userRoleRepository.deleteAll(existingRoles);

        userRoleRepository.flush();

        // Assign a different role directly in the test database.

        Role instructorRole = roleRepository
                .findByName(RoleName.INSTRUCTOR)
                .orElseThrow();

        userRoleRepository.saveAndFlush(
                new UserRole(user, instructorRole)
        );

        flushAndClear();

        // The same JWT must use the current database role.

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("INSTRUCTOR"));
    }

    @Test
    @DisplayName("AUTH-INT-020: Account without roles is rejected")
    void accountWithoutRolesIsRejected() throws Exception {

        String email = uniqueEmail();

        String token = registerAndGetToken(email);

        User user = findUser(email);

        Long userId = user.getId();

        List<UserRole> existingRoles =
                userRoleRepository.findAllByUser_Id(userId);

        userRoleRepository.deleteAll(existingRoles);

        flushAndClear();

        assertTrue(
                userRoleRepository.findAllByUser_Id(userId)
                        .isEmpty()
        );

        assertUnauthorized(token);
    }

    // ==========================================
    // Privilege escalation prevention tests
    // ==========================================

    @Test
    @DisplayName("AUTH-INT-021: JWT role claims cannot elevate privileges")
    void jwtRoleClaimsCannotElevatePrivileges() throws Exception {

        String email = uniqueEmail();

        registerAndGetToken(email);

        User user = findUser(email);

        Instant now = Instant.now();

        // Create a correctly signed token containing
        // elevated roles that the account does not possess.

        String token = createSignedToken(
                user.getId().toString(),
                ISSUER,
                AUDIENCE,
                now,
                now.plusSeconds(300),
                List.of("ADMIN", "INSTRUCTOR")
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
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"));
    }

    @Test
    @DisplayName("AUTH-INT-022: Registration cannot assign elevated roles")
    void registrationCannotAssignElevatedRoles() throws Exception {

        String email = uniqueEmail();

        String request = """
                {
                    "firstName": "Test",
                    "lastName": "Student",
                    "email": "%s",
                    "password": "%s",
                    "role": "ADMIN",
                    "roles": ["ADMIN", "INSTRUCTOR"]
                }
                """.formatted(email, PASSWORD);

        var result = mockMvc.perform(
                        post(REGISTER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(request)
                )
                .andReturn();

        int status = result.getResponse().getStatus();

        // Both secure outcomes are acceptable:
        // 400: Unknown registration fields are rejected.
        // 201: Unknown fields are ignored and STUDENT is assigned.

        assertTrue(
                status == 400 || status == 201,
                "Registration must reject or ignore elevated roles"
        );

        flushAndClear();

        if (status == 400) {

            assertFalse(
                    userRepository.existsByEmail(email)
            );

            return;
        }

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

        String token = JsonPath.read(
                result.getResponse().getContentAsString(),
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
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"));
    }

    // ==========================================
    // JWT helper
    // ==========================================

    private String createSignedToken(
            String subject,
            String issuer,
            String audience,
            Instant issuedAt,
            Instant expiresAt,
            List<String> roles
    ) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuer(issuer)
                .audience(List.of(audience))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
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

    // ==========================================
    // Authentication helpers
    // ==========================================

    private void assertUnauthorized(
            String token
    ) throws Exception {

        mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());
    }

    private String uniqueEmail() {

        return "auth-security-test-" +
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

    private User findUser(String email) {

        flushAndClear();

        return userRepository.findByEmail(email)
                .orElseThrow();
    }

    private void flushAndClear() {

        entityManager.flush();

        entityManager.clear();
    }
}
