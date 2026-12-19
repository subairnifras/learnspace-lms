package com.learnspace.lms.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenError;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationEntryPointTest {

    private static final String REQUEST_PATH =
            "/api/v1/auth/me";

    private static final String SENSITIVE_DETAILS =
            "internal-sensitive-test-details";

    private JsonMapper jsonMapper;

    private JwtAuthenticationEntryPoint entryPoint;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();

        entryPoint =
                new JwtAuthenticationEntryPoint(jsonMapper);

        request = new MockHttpServletRequest(
                "GET",
                REQUEST_PATH
        );

        response = new MockHttpServletResponse();
    }

    // ==========================================
    // HTTP status tests
    // ==========================================

    @Test
    @DisplayName("JWT-ERR-001: Missing authentication returns 401")
    void missingAuthenticationReturnsUnauthorized()
            throws Exception {

        commence(missingAuthentication());

        assertEquals(
                HttpStatus.UNAUTHORIZED.value(),
                response.getStatus()
        );

        assertEquals(
                "UNAUTHORIZED",
                readBody().get("code").asText()
        );
    }

    @Test
    @DisplayName("JWT-ERR-002: Invalid bearer token returns 401")
    void invalidTokenReturns401()
            throws Exception {

        commence(invalidToken());

        assertEquals(
                HttpStatus.UNAUTHORIZED.value(),
                response.getStatus()
        );

        assertEquals(
                "UNAUTHORIZED",
                readBody().get("code").asText()
        );
    }

    @Test
    @DisplayName("JWT-ERR-003: Invalid bearer request returns 400")
    void invalidRequestReturns400()
            throws Exception {

        commence(invalidRequest());

        assertEquals(
                HttpStatus.BAD_REQUEST.value(),
                response.getStatus()
        );

        assertEquals(
                "INVALID_REQUEST",
                readBody().get("code").asText()
        );
    }

    @Test
    @DisplayName("JWT-ERR-004: Internal authentication failure returns 500")
    void internalAuthenticationFailureReturnsServerError()
            throws Exception {

        commence(internalFailure());

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                response.getStatus()
        );

        assertEquals(
                "INTERNAL_SERVER_ERROR",
                readBody().get("code").asText()
        );

        assertEquals(
                "An unexpected server error occurred",
                readBody().get("message").asText()
        );
    }

    // ==========================================
    // WWW-Authenticate header tests
    // ==========================================

    @Test
    @DisplayName("JWT-ERR-005: Missing authentication includes Bearer challenge")
    void missingAuthenticationIncludesBearerChallenge()
            throws Exception {

        commence(missingAuthentication());

        assertEquals(
                "Bearer",
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    @DisplayName("JWT-ERR-006: Invalid token includes invalid_token challenge")
    void invalidTokenIncludesCorrectChallenge()
            throws Exception {

        commence(invalidToken());

        assertEquals(
                "Bearer error=\"invalid_token\"",
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    @DisplayName("JWT-ERR-007: Invalid request includes invalid_request challenge")
    void invalidRequestIncludesCorrectChallenge()
            throws Exception {

        commence(invalidRequest());

        assertEquals(
                "Bearer error=\"invalid_request\"",
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    @DisplayName("JWT-ERR-008: Internal failure excludes authentication challenge")
    void internalFailureExcludesAuthenticationChallenge()
            throws Exception {

        commence(internalFailure());

        assertNull(
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    // ==========================================
    // HTTP response configuration tests
    // ==========================================

    @Test
    @DisplayName("JWT-ERR-009: Error response uses JSON content type")
    void responseUsesJsonContentType()
            throws Exception {

        commence(missingAuthentication());

        String contentType = response.getContentType();

        assertNotNull(contentType);

        assertTrue(
                MediaType.APPLICATION_JSON.isCompatibleWith(
                        MediaType.parseMediaType(contentType)
                )
        );
    }

    @Test
    @DisplayName("JWT-ERR-010: Error response uses UTF-8 encoding")
    void responseUsesUtf8Encoding()
            throws Exception {

        commence(missingAuthentication());

        assertEquals(
                StandardCharsets.UTF_8.name(),
                response.getCharacterEncoding()
        );
    }

    @Test
    @DisplayName("JWT-ERR-011: Authentication errors prevent caching")
    void authenticationErrorsPreventCaching()
            throws Exception {

        AuthenticationException[] exceptions = {
                missingAuthentication(),
                invalidToken(),
                invalidRequest(),
                internalFailure()
        };

        for (AuthenticationException exception : exceptions) {

            response = new MockHttpServletResponse();

            commence(exception);

            assertEquals(
                    "no-store",
                    response.getHeader(
                            HttpHeaders.CACHE_CONTROL
                    )
            );
        }
    }

    // ==========================================
    // Standardized JSON response tests
    // ==========================================

    @Test
    @DisplayName("JWT-ERR-012: Error response contains standardized JSON fields")
    void responseContainsStandardizedJsonFields()
            throws Exception {

        Instant before = Instant.now();

        commence(missingAuthentication());

        Instant after = Instant.now();

        JsonNode body = readBody();

        assertTrue(body.isObject());

        assertEquals(7, body.size());

        assertTrue(body.hasNonNull("timestamp"));

        assertTrue(body.hasNonNull("status"));

        assertTrue(body.hasNonNull("error"));

        assertTrue(body.hasNonNull("code"));

        assertTrue(body.hasNonNull("message"));

        assertTrue(body.hasNonNull("path"));

        assertTrue(body.hasNonNull("fieldErrors"));

        assertEquals(
                401,
                body.get("status").asInt()
        );

        assertEquals(
                "Unauthorized",
                body.get("error").asText()
        );

        assertEquals(
                "UNAUTHORIZED",
                body.get("code").asText()
        );

        assertEquals(
                "Authentication is required or has failed",
                body.get("message").asText()
        );

        assertEquals(
                REQUEST_PATH,
                body.get("path").asText()
        );

        assertTrue(
                body.get("fieldErrors").isArray()
        );

        assertEquals(
                0,
                body.get("fieldErrors").size()
        );

        Instant timestamp = jsonMapper.treeToValue(
                body.get("timestamp"),
                Instant.class
        );

        assertNotNull(timestamp);

        assertFalse(timestamp.isBefore(before));

        assertFalse(timestamp.isAfter(after));
    }

    @Test
    @DisplayName("JWT-ERR-013: Request path is preserved without query parameters")
    void requestPathIsPreserved()
            throws Exception {

        String customPath =
                "/api/v1/courses/123";

        request.setRequestURI(customPath);

        request.setQueryString(
                "example=private-test-value"
        );

        commence(missingAuthentication());

        assertEquals(
                customPath,
                readBody().get("path").asText()
        );

        assertFalse(
                response.getContentAsString()
                        .contains("private-test-value")
        );
    }

    // ==========================================
    // Sensitive information protection tests
    // ==========================================

    @Test
    @DisplayName("JWT-ERR-014: Sensitive exception details are not exposed")
    void sensitiveExceptionDetailsAreNotExposed()
            throws Exception {

        AuthenticationException[] exceptions = {
                missingAuthentication(),
                invalidToken(),
                invalidRequest(),
                internalFailure()
        };

        for (AuthenticationException exception : exceptions) {

            response = new MockHttpServletResponse();

            commence(exception);

            String body =
                    response.getContentAsString();

            assertFalse(
                    body.contains(SENSITIVE_DETAILS)
            );

            assertFalse(
                    body.contains("passwordHash")
            );

            assertFalse(
                    body.contains("stackTrace")
            );

            assertFalse(
                    body.contains(
                            exception.getClass().getName()
                    )
            );

            for (String headerName :
                    response.getHeaderNames()) {

                for (String headerValue :
                        response.getHeaders(headerName)) {

                    assertFalse(
                            headerValue.contains(
                                    SENSITIVE_DETAILS
                            )
                    );
                }
            }
        }
    }

    // ==========================================
    // Defensive behavior tests
    // ==========================================

    @Test
    @DisplayName("JWT-ERR-015: Already committed response remains unchanged")
    void committedResponseRemainsUnchanged()
            throws Exception {

        response.setStatus(
                HttpStatus.OK.value()
        );

        response.setContentType(
                MediaType.TEXT_PLAIN_VALUE
        );

        response.getWriter().write(
                "existing-response"
        );

        response.flushBuffer();

        assertTrue(response.isCommitted());

        commence(invalidToken());

        assertEquals(
                HttpStatus.OK.value(),
                response.getStatus()
        );

        assertEquals(
                "existing-response",
                response.getContentAsString()
        );

        assertNull(
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );

        assertNull(
                response.getHeader(
                        HttpHeaders.CACHE_CONTROL
                )
        );
    }

    @Test
    @DisplayName("JWT-ERR-016: Null JSON mapper is rejected")
    void nullJsonMapperIsRejected() {

        NullPointerException exception =
                assertThrows(
                        NullPointerException.class,
                        () -> new JwtAuthenticationEntryPoint(null)
                );

        assertEquals(
                "JSON mapper is required",
                exception.getMessage()
        );
    }

    // ==========================================
    // Test helpers
    // ==========================================

    private void commence(
            AuthenticationException exception
    ) throws Exception {

        entryPoint.commence(
                request,
                response,
                exception
        );
    }

    private JsonNode readBody()
            throws Exception {

        return jsonMapper.readTree(
                response.getContentAsByteArray()
        );
    }

    private AuthenticationException missingAuthentication() {

        return new InsufficientAuthenticationException(
                SENSITIVE_DETAILS
        );
    }

    private AuthenticationException invalidToken() {

        return new InvalidBearerTokenException(
                SENSITIVE_DETAILS
        );
    }

    private AuthenticationException invalidRequest() {

        BearerTokenError error =
                new BearerTokenError(
                        "invalid_request",
                        HttpStatus.BAD_REQUEST,
                        SENSITIVE_DETAILS,
                        null
                );

        return new OAuth2AuthenticationException(error);
    }

    private AuthenticationException internalFailure() {

        return new AuthenticationServiceException(
                SENSITIVE_DETAILS
        );
    }
}
