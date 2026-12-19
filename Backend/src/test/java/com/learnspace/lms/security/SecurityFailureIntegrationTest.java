package com.learnspace.lms.security;

import com.learnspace.lms.config.SecurityConfig;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import org.springframework.dao.DataAccessResourceFailureException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;

import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(
        classes = SecurityFailureIntegrationTest.TestApplication.class
)
@WebAppConfiguration
@TestPropertySource(properties = {
        "learnspace.security.cors.allowed-origins=http://localhost:5173"
})
class SecurityFailureIntegrationTest {

    private static final String ME =
            "/api/v1/auth/me";

    private static final String TOKEN =
            "security-failure-test-token";

    private static final String BEARER =
            "Bearer " + TOKEN;

    private static final String SECRET =
            "internal-sensitive-infrastructure-details";

    private static final String CAUSE =
            "internal-sensitive-root-cause";

    private static final String UNAUTHORIZED_MESSAGE =
            "Authentication is required or has failed";

    private static final String SERVER_ERROR_MESSAGE =
            "An unexpected server error occurred";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private JsonMapper mapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        reset(jwtDecoder, userDetailsService);

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(
                        SecurityMockMvcConfigurers.springSecurity()
                )
                .build();
    }

    // ==========================================
    // Missing and invalid authentication
    // ==========================================

    @Test
    @DisplayName("SEC-FAIL-001: Missing authentication returns safe 401")
    void missingAuthentication() throws Exception {

        MvcResult result = expectError(
                mockMvc.perform(get(ME)),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                UNAUTHORIZED_MESSAGE
        );

        assertEquals(
                "Bearer",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        verifyNoInteractions(
                jwtDecoder,
                userDetailsService
        );
    }

    @Test
    @DisplayName("SEC-FAIL-002: Malformed bearer header returns safe 401")
    void malformedBearerHeader() throws Exception {

        MvcResult result = expectError(
                mockMvc.perform(
                        get(ME)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + SECRET + " invalid"
                                )
                ),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                UNAUTHORIZED_MESSAGE
        );

        assertEquals(
                "Bearer error=\"invalid_token\"",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        verifyNoInteractions(
                jwtDecoder,
                userDetailsService
        );
    }

    @Test
    @DisplayName("SEC-FAIL-003: Invalid JWT returns safe 401")
    void invalidJwt() throws Exception {

        when(jwtDecoder.decode(TOKEN))
                .thenThrow(
                        new BadJwtException(SECRET)
                );

        MvcResult result = expectError(
                authenticatedRequest(),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                UNAUTHORIZED_MESSAGE
        );

        assertEquals(
                "Bearer error=\"invalid_token\"",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        verify(jwtDecoder).decode(TOKEN);

        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("SEC-FAIL-004: Missing user account returns safe 401")
    void missingUserAccount() throws Exception {

        configureDecodedJwt();

        when(userDetailsService.loadUserById(1L))
                .thenThrow(
                        new UsernameNotFoundException(
                                SECRET
                        )
                );

        MvcResult result = expectError(
                authenticatedRequest(),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                UNAUTHORIZED_MESSAGE
        );

        assertEquals(
                "Bearer error=\"invalid_token\"",
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        verify(jwtDecoder).decode(TOKEN);

        verify(userDetailsService).loadUserById(1L);
    }

    // ==========================================
    // Internal infrastructure failures
    // ==========================================

    @Test
    @DisplayName("SEC-FAIL-005: JWT decoder infrastructure failure returns safe 500")
    void decoderInfrastructureFailure() throws Exception {

        when(jwtDecoder.decode(TOKEN))
                .thenThrow(
                        new JwtException(
                                SECRET,
                                new IllegalStateException(CAUSE)
                        )
                );

        assertInternalError(
                authenticatedRequest()
        );

        verify(jwtDecoder).decode(TOKEN);

        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("SEC-FAIL-006: Authentication service failure returns safe 500")
    void authenticationServiceFailure() throws Exception {

        configureDecodedJwt();

        when(userDetailsService.loadUserById(1L))
                .thenThrow(
                        new AuthenticationServiceException(
                                SECRET,
                                new IllegalStateException(CAUSE)
                        )
                );

        assertInternalError(
                authenticatedRequest()
        );

        verify(jwtDecoder).decode(TOKEN);

        verify(userDetailsService).loadUserById(1L);
    }

    @Test
    @DisplayName("SEC-FAIL-007: Database account lookup failure returns safe 500")
    void databaseLookupFailure() throws Exception {

        configureDecodedJwt();

        when(userDetailsService.loadUserById(1L))
                .thenThrow(
                        new DataAccessResourceFailureException(
                                SECRET,
                                new IllegalStateException(CAUSE)
                        )
                );

        assertInternalError(
                authenticatedRequest()
        );

        verify(jwtDecoder).decode(TOKEN);

        verify(userDetailsService).loadUserById(1L);
    }

    // ==========================================
    // Recovery and stateless authentication
    // ==========================================

    @Test
    @DisplayName("SEC-FAIL-008: Authentication recovers after rejected request")
    void authenticationRecovery() throws Exception {

        when(jwtDecoder.decode(TOKEN))
                .thenThrow(
                        new BadJwtException(SECRET)
                );

        expectError(
                authenticatedRequest(),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                UNAUTHORIZED_MESSAGE
        );

        reset(jwtDecoder, userDetailsService);

        configureDecodedJwt();

        CustomUserDetails principal =
                createPrincipal();

        when(userDetailsService.loadUserById(1L))
                .thenReturn(principal);

        MvcResult result = authenticatedRequest()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(
                        jsonPath("$.email")
                                .value("student@example.com")
                )
                .andExpect(
                        jsonPath("$.password").doesNotExist()
                )
                .andExpect(
                        jsonPath("$.passwordHash").doesNotExist()
                )
                .andReturn();

        assertNull(
                principal.getPassword()
        );

        assertNull(
                result.getRequest().getSession(false)
        );

        expectError(
                mockMvc.perform(get(ME)),
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                UNAUTHORIZED_MESSAGE
        );
    }

    // ==========================================
    // Error assertion helpers
    // ==========================================

    private void assertInternalError(
            ResultActions action
    ) throws Exception {

        MvcResult result = expectError(
                action,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                SERVER_ERROR_MESSAGE
        );

        assertNull(
                result.getResponse().getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                ),
                "Internal failures must not return an authentication challenge"
        );
    }

    private MvcResult expectError(
            ResultActions action,
            HttpStatus expectedStatus,
            String code,
            String message
    ) throws Exception {

        MvcResult result = action
                .andExpect(
                        status().is(
                                expectedStatus.value()
                        )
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
                                .value(expectedStatus.value())
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(
                                        expectedStatus.getReasonPhrase()
                                )
                )
                .andExpect(
                        jsonPath("$.code").value(code)
                )
                .andExpect(
                        jsonPath("$.message").value(message)
                )
                .andExpect(
                        jsonPath("$.path").value(ME)
                )
                .andExpect(
                        jsonPath("$.timestamp").exists()
                )
                .andExpect(
                        jsonPath("$.fieldErrors").isArray()
                )
                .andReturn();

        JsonNode body = mapper.readTree(
                result.getResponse()
                        .getContentAsByteArray()
        );

        assertTrue(body.isObject());

        assertEquals(7, body.size());

        assertEquals(
                0,
                body.get("fieldErrors").size()
        );

        assertNoSensitiveInformation(result);

        assertNull(
                result.getRequest().getSession(false)
        );

        return result;
    }

    private void assertNoSensitiveInformation(
            MvcResult result
    ) throws Exception {

        String body = result.getResponse()
                .getContentAsString();

        List<String> forbiddenValues = List.of(
                SECRET,
                CAUSE,
                TOKEN,
                "passwordHash",
                "stackTrace",
                "rejectedValue",
                "accessToken",
                "JwtException",
                "AuthenticationServiceException",
                "DataAccessResourceFailureException",
                "IllegalStateException",
                "org.springframework.",
                "java.lang."
        );

        for (String value : forbiddenValues) {

            assertFalse(
                    body.contains(value),
                    "Sensitive information found in error body"
            );
        }

        for (String header :
                result.getResponse().getHeaderNames()) {

            for (String value :
                    result.getResponse().getHeaders(header)) {

                assertFalse(value.contains(SECRET));

                assertFalse(value.contains(CAUSE));

                assertFalse(value.contains(TOKEN));
            }
        }
    }

    // ==========================================
    // Authentication helpers
    // ==========================================

    private ResultActions authenticatedRequest()
            throws Exception {

        return mockMvc.perform(
                get(ME)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                BEARER
                        )
        );
    }

    private void configureDecodedJwt() {

        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue(TOKEN)
                .header("alg", "HS256")
                .subject("1")
                .issuer("learnspace-lms-test")
                .audience(
                        List.of("learnspace-api-test")
                )
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .jti(UUID.randomUUID().toString())
                .claim("roles", List.of("STUDENT"))
                .build();

        when(jwtDecoder.decode(TOKEN))
                .thenReturn(jwt);
    }

    private CustomUserDetails createPrincipal() {

        User user = new User(
                "Test",
                "Student",
                "student@example.com",
                "test-password-hash"
        );

        ReflectionTestUtils.setField(
                user,
                "id",
                1L
        );

        user.setActive(true);

        return new CustomUserDetails(
                user,
                Set.of(RoleName.STUDENT)
        );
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

            return mock(
                    CustomUserDetailsService.class
            );
        }

        @Bean
        TestController testController() {

            return new TestController();
        }
    }

    // ==========================================
    // Test-only protected controller
    // ==========================================

    @RestController
    static class TestController {

        @GetMapping(ME)
        public Map<String, Object> me(
                @AuthenticationPrincipal
                CustomUserDetails principal
        ) {

            return Map.of(
                    "id", principal.getId(),
                    "email", principal.getEmail(),
                    "roles", principal.getRoles()
            );
        }
    }
}
