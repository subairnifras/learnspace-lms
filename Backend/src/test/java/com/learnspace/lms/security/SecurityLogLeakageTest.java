package com.learnspace.lms.security;

import com.learnspace.lms.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import org.springframework.dao.DataAccessResourceFailureException;

import org.springframework.http.HttpStatus;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(OutputCaptureExtension.class)
class SecurityLogLeakageTest {

    private static final String PATH =
            "/api/v1/auth/login";

    private static final String PASSWORD =
            "Sensitive-Test-Password-2026!";

    private static final String PASSWORD_HASH =
            "$2b$12$SensitiveTestPasswordHashMarker";

    private static final String TOKEN =
            "sensitive-test-jwt-token-marker";

    private static final String DB_PASSWORD =
            "sensitive-test-database-password";

    private static final String INTERNAL_MESSAGE =
            "sensitive-internal-exception-message";

    private static final String ROOT_CAUSE =
            "sensitive-internal-root-cause";

    private static final String REQUEST_VALUE =
            "sensitive-request-body-value";

    private JwtAuthenticationEntryPoint entryPoint;

    private GlobalExceptionHandler exceptionHandler;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        JsonMapper mapper = JsonMapper.builder().build();

        entryPoint = new JwtAuthenticationEntryPoint(mapper);

        exceptionHandler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest(
                "POST",
                PATH
        );

        response = new MockHttpServletResponse();
    }

    @Test
    @DisplayName("SEC-LOG-001: Authentication infrastructure logs exclude sensitive exception messages")
    void authenticationFailureLogs(
            CapturedOutput output
    ) throws Exception {

        AuthenticationServiceException exception =
                new AuthenticationServiceException(
                        INTERNAL_MESSAGE,
                        new IllegalStateException(ROOT_CAUSE)
                );

        entryPoint.commence(
                request,
                response,
                exception
        );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                response.getStatus()
        );

        assertTrue(
                output.getAll().contains(
                        "Authentication service failure"
                ),
                "Expected authentication failure log was not captured"
        );

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-002: Authentication failure logs exclude plaintext passwords")
    void passwordLeakage(
            CapturedOutput output
    ) throws Exception {

        entryPoint.commence(
                request,
                response,
                new AuthenticationServiceException(
                        PASSWORD
                )
        );

        assertEquals(500, response.getStatus());

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-003: Authentication failure logs exclude password hashes")
    void passwordHashLeakage(
            CapturedOutput output
    ) throws Exception {

        entryPoint.commence(
                request,
                response,
                new AuthenticationServiceException(
                        PASSWORD_HASH
                )
        );

        assertEquals(500, response.getStatus());

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-004: Authentication failure logs exclude JWT tokens")
    void jwtTokenLeakage(
            CapturedOutput output
    ) throws Exception {

        request.addHeader(
                "Authorization",
                "Bearer " + TOKEN
        );

        entryPoint.commence(
                request,
                response,
                new AuthenticationServiceException(
                        TOKEN
                )
        );

        assertEquals(500, response.getStatus());

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-005: Unexpected database errors exclude sensitive credentials")
    void databaseCredentialLeakage(
            CapturedOutput output
    ) {

        DataAccessResourceFailureException exception =
                new DataAccessResourceFailureException(
                        DB_PASSWORD,
                        new IllegalStateException(ROOT_CAUSE)
                );

        var result = exceptionHandler
                .handleUnexpectedException(
                        exception,
                        request
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                result.getStatusCode()
        );

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-006: Internal authentication errors exclude sensitive details")
    void internalAuthenticationLeakage(
            CapturedOutput output
    ) {

        InternalAuthenticationServiceException exception =
                new InternalAuthenticationServiceException(
                        INTERNAL_MESSAGE,
                        new IllegalStateException(ROOT_CAUSE)
                );

        var result = exceptionHandler
                .handleAuthenticationServiceFailure(
                        exception,
                        request
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                result.getStatusCode()
        );

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-007: Invalid credential handling excludes passwords")
    void invalidCredentialLeakage(
            CapturedOutput output
    ) {

        BadCredentialsException exception =
                new BadCredentialsException(
                        PASSWORD
                );

        var result = exceptionHandler
                .handleBadCredentials(
                        exception,
                        request
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                result.getStatusCode()
        );

        assertNoSensitiveLogs(output);
    }

    @Test
    @DisplayName("SEC-LOG-008: Unexpected request errors exclude sensitive request values")
    void requestValueLeakage(
            CapturedOutput output
    ) {

        request.setContentType("application/json");

        request.setContent(
                ("{\"value\":\"" + REQUEST_VALUE + "\"}")
                        .getBytes(
                                java.nio.charset.StandardCharsets.UTF_8
                        )
        );

        IllegalStateException exception =
                new IllegalStateException(
                        REQUEST_VALUE,
                        new IllegalArgumentException(ROOT_CAUSE)
                );

        var result = exceptionHandler
                .handleUnexpectedException(
                        exception,
                        request
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                result.getStatusCode()
        );

        assertNoSensitiveLogs(output);
    }

    private void assertNoSensitiveLogs(
            CapturedOutput output
    ) {

        String logs = output.getAll();

        List<String> forbiddenValues = List.of(
                PASSWORD,
                PASSWORD_HASH,
                TOKEN,
                DB_PASSWORD,
                INTERNAL_MESSAGE,
                ROOT_CAUSE,
                REQUEST_VALUE
        );

        for (int index = 0;
             index < forbiddenValues.size();
             index++) {

            assertFalse(
                    logs.contains(
                            forbiddenValues.get(index)
                    ),
                    "Sensitive log marker detected at index "
                            + index
            );
        }
    }
}