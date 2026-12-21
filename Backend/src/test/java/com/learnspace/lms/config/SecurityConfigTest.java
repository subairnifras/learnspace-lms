package com.learnspace.lms.config;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.security.CustomUserDetailsService;
import com.learnspace.lms.security.CurrentUserJwtAuthenticationConverter;
import com.learnspace.lms.security.JwtAuthenticationEntryPoint;
import com.learnspace.lms.security.CustomAccessDeniedHandler;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;

import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(
        classes = SecurityConfigTest.TestApplication.class
)
@WebAppConfiguration
@TestPropertySource(properties = {
        "learnspace.security.cors.allowed-origins=http://localhost:5173"
})
class SecurityConfigTest {

    private static final String FRONTEND_ORIGIN =
            "http://localhost:5173";

    private static final String REGISTER =
            "/api/v1/auth/register";

    private static final String LOGIN =
            "/api/v1/auth/login";

    private static final String ME =
            "/api/v1/auth/me";

    private static final String TOKEN =
            "test-token";

    private static final String BEARER =
            "Bearer " + TOKEN;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        reset(jwtDecoder, userDetailsService);

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    // ==========================================
    // Configuration tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-001: Security configuration loads")
    void securityConfigurationLoads() {

        assertNotNull(
                context.getBean(SecurityConfig.class)
        );

        assertNotNull(
                context.getBean(
                        CurrentUserJwtAuthenticationConverter.class
                )
        );
    }

    // ==========================================
    // Public endpoint tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-002: Registration is public")
    void registrationIsPublic() throws Exception {

        mockMvc.perform(
                        post(REGISTER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isOk())
                .andExpect(content().string("register"));

        verifyNoInteractions(jwtDecoder, userDetailsService);
    }

    @Test
    @DisplayName("SEC-CONFIG-003: Login is public")
    void loginIsPublic() throws Exception {

        mockMvc.perform(
                        post(LOGIN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isOk())
                .andExpect(content().string("login"));

        verifyNoInteractions(jwtDecoder, userDetailsService);
    }

    @Test
    @DisplayName("SEC-CONFIG-004: Health endpoint is public")
    void healthEndpointIsPublic() throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("SEC-CONFIG-005: Info endpoint is public")
    void infoEndpointIsPublic() throws Exception {

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk());
    }

    // ==========================================
    // Protected endpoint tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-006: Current user requires authentication")
    void currentUserRequiresAuthentication() throws Exception {

        mockMvc.perform(get(ME))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(jwtDecoder, userDetailsService);
    }

    @Test
    @DisplayName("SEC-CONFIG-007: Valid bearer token is accepted")
    void validBearerTokenIsAccepted() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.STUDENT),
                List.of("STUDENT")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email")
                        .value("student@example.com"));

        verify(jwtDecoder).decode(TOKEN);
        verify(userDetailsService).loadUserById(1L);
    }

    @Test
    @DisplayName("SEC-CONFIG-008: Invalid bearer token is rejected")
    void invalidBearerTokenIsRejected() throws Exception {

        when(jwtDecoder.decode(TOKEN))
                .thenThrow(new BadJwtException("Invalid token"));

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("SEC-CONFIG-009: Inactive account is rejected")
    void inactiveAccountIsRejected() throws Exception {

        configureAuthentication(
                false,
                Set.of(RoleName.STUDENT),
                List.of("STUDENT")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SEC-CONFIG-010: Missing account is rejected")
    void missingAccountIsRejected() throws Exception {

        when(jwtDecoder.decode(TOKEN))
                .thenReturn(createJwt(List.of("STUDENT")));

        when(userDetailsService.loadUserById(1L))
                .thenThrow(
                        new UsernameNotFoundException(
                                "User account is unavailable"
                        )
                );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // Database authority tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-011: Student authority is retrieved")
    void studentAuthorityIsRetrieved() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.STUDENT),
                List.of("STUDENT")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities[0]")
                        .value("ROLE_STUDENT"));
    }

    @Test
    @DisplayName("SEC-CONFIG-012: Admin authority is retrieved")
    void adminAuthorityIsRetrieved() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.ADMIN),
                List.of("ADMIN")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities[0]")
                        .value("ROLE_ADMIN"));
    }

    @Test
    @DisplayName("SEC-CONFIG-013: Instructor authority is retrieved")
    void instructorAuthorityIsRetrieved() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.INSTRUCTOR),
                List.of("INSTRUCTOR")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities[0]")
                        .value("ROLE_INSTRUCTOR"));
    }

    @Test
    @DisplayName("SEC-CONFIG-014: Multiple database roles are supported")
    void multipleDatabaseRolesAreSupported() throws Exception {

        configureAuthentication(
                true,
                Set.of(
                        RoleName.STUDENT,
                        RoleName.INSTRUCTOR,
                        RoleName.ADMIN
                ),
                List.of("STUDENT")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities.length()").value(3));
    }

    @Test
    @DisplayName("SEC-CONFIG-015: Token roles cannot elevate privileges")
    void tokenRolesCannotElevatePrivileges() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.STUDENT),
                List.of("ADMIN")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities.length()").value(1))
                .andExpect(jsonPath("$.authorities[0]")
                        .value("ROLE_STUDENT"));
    }

    @Test
    @DisplayName("SEC-CONFIG-016: Missing token roles use database roles")
    void missingTokenRolesUseDatabaseRoles() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.STUDENT),
                null
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities[0]")
                        .value("ROLE_STUDENT"));
    }

    @Test
    @DisplayName("SEC-CONFIG-017: Blank token roles are ignored")
    void blankTokenRolesAreIgnored() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.INSTRUCTOR),
                List.of(" ", "ADMIN", "")
        );

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorities.length()").value(1))
                .andExpect(jsonPath("$.authorities[0]")
                        .value("ROLE_INSTRUCTOR"));
    }

    // ==========================================
    // Default-deny authorization tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-018: Unlisted endpoint rejects anonymous access")
    void unlistedEndpointRejectsAnonymousAccess() throws Exception {

        mockMvc.perform(get("/api/test/protected"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SEC-CONFIG-019: Unlisted endpoint rejects authenticated access")
    void unlistedEndpointRejectsAuthenticatedAccess() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.ADMIN),
                List.of("ADMIN")
        );

        mockMvc.perform(
                        get("/api/test/protected")
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SEC-CONFIG-020: Unlisted POST endpoint is denied")
    void unlistedPostEndpointIsDenied() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.STUDENT),
                List.of("STUDENT")
        );

        mockMvc.perform(
                        post("/api/test/protected")
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isForbidden());
    }

    // ==========================================
    // CORS tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-021: Allowed frontend origin is accepted")
    void allowedFrontendOriginIsAccepted() throws Exception {

        mockMvc.perform(
                        options(ME)
                                .header(
                                        HttpHeaders.ORIGIN,
                                        FRONTEND_ORIGIN
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                        "GET"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                                        "Authorization"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        header().string(
                                HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                                FRONTEND_ORIGIN
                        )
                );
    }

    @Test
    @DisplayName("SEC-CONFIG-022: Untrusted origin is rejected")
    void untrustedOriginIsRejected() throws Exception {

        mockMvc.perform(
                        options(ME)
                                .header(
                                        HttpHeaders.ORIGIN,
                                        "https://untrusted.example"
                                )
                                .header(
                                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                                        "GET"
                                )
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("SEC-CONFIG-023: CORS credentials are disabled")
    void corsCredentialsAreDisabled() {

        CorsConfigurationSource source =
                context.getBean(
                        "corsConfigurationSource",
                        CorsConfigurationSource.class
                );

        var configuration =
                source.getCorsConfiguration(
                        new MockHttpServletRequest("GET", ME)
                );

        assertNotNull(configuration);

        assertEquals(
                Boolean.FALSE,
                configuration.getAllowCredentials()
        );
    }

    // ==========================================
    // Stateless and credential protection tests
    // ==========================================

    @Test
    @DisplayName("SEC-CONFIG-024: Authentication does not create a session")
    void authenticationDoesNotCreateSession() throws Exception {

        configureAuthentication(
                true,
                Set.of(RoleName.STUDENT),
                List.of("STUDENT")
        );

        var result = mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andReturn();

        assertNull(
                result.getRequest().getSession(false)
        );

        mockMvc.perform(get(ME))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SEC-CONFIG-025: Principal password hash is erased")
    void principalPasswordHashIsErased() throws Exception {

        CustomUserDetails principal =
                configureAuthentication(
                        true,
                        Set.of(RoleName.STUDENT),
                        List.of("STUDENT")
                );

        assertNotNull(principal.getPassword());

        mockMvc.perform(
                        get(ME)
                                .header(HttpHeaders.AUTHORIZATION, BEARER)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertNull(principal.getPassword());
    }

    // ==========================================
    // Authentication helpers
    // ==========================================

    private CustomUserDetails configureAuthentication(
            boolean active,
            Set<RoleName> databaseRoles,
            List<String> tokenRoles
    ) {

        User user = new User(
                "Test",
                "Student",
                "student@example.com",
                "test-password-hash"
        );

        ReflectionTestUtils.setField(user, "id", 1L);

        user.setActive(active);

        CustomUserDetails principal =
                new CustomUserDetails(user, databaseRoles);

        when(jwtDecoder.decode(TOKEN))
                .thenReturn(createJwt(tokenRoles));

        when(userDetailsService.loadUserById(1L))
                .thenReturn(principal);

        return principal;
    }

    private Jwt createJwt(List<String> roles) {

        Instant now = Instant.now();

        Jwt.Builder builder = Jwt.withTokenValue(TOKEN)
                .header("alg", "HS256")
                .subject("1")
                .issuer("learnspace-lms-test")
                .audience(List.of("learnspace-api-test"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300));

        if (roles != null) {
            builder.claim("roles", roles);
        }

        return builder.build();
    }

    // ==========================================
    // Test application configuration
    // ==========================================

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            CurrentUserJwtAuthenticationConverter.class,
            JwtAuthenticationEntryPoint.class,
            CustomAccessDeniedHandler.class
    })
    static class TestApplication {

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return mock(JwtDecoder.class);
        }

        @Bean
        CustomUserDetailsService userDetailsService() {
            return mock(CustomUserDetailsService.class);
        }

        @Bean
        TestController testController() {
            return new TestController();
        }
    }

    // ==========================================
    // Test-only controller
    // ==========================================

    @RestController
    static class TestController {

        @PostMapping(REGISTER)
        public String register() {
            return "register";
        }

        @PostMapping(LOGIN)
        public String login() {
            return "login";
        }

        @GetMapping("/actuator/health")
        public String health() {
            return "UP";
        }

        @GetMapping("/actuator/info")
        public String info() {
            return "info";
        }

        @GetMapping(ME)
        public Map<String, Object> me(
                @AuthenticationPrincipal CustomUserDetails principal
        ) {

            return Map.of(
                    "id", principal.getId(),
                    "email", principal.getEmail(),
                    "authorities",
                    principal.getAuthorities()
                            .stream()
                            .map(authority -> authority.getAuthority())
                            .toList()
            );
        }

        @GetMapping("/api/test/protected")
        public String protectedEndpoint() {
            return "protected";
        }

        @PostMapping("/api/test/protected")
        public String protectedPostEndpoint() {
            return "post-success";
        }
    }
}
