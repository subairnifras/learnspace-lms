package com.learnspace.lms.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.access.AccessDeniedException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CustomAccessDeniedHandlerTest {

    private static final String REQUEST_PATH =
            "/api/v1/courses/123";

    private static final String SENSITIVE_DETAILS =
            "internal-sensitive-permission-details";

    private static final String EXPECTED_MESSAGE =
            "You do not have permission to access this resource";

    private JsonMapper jsonMapper;

    private CustomAccessDeniedHandler handler;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        jsonMapper = JsonMapper.builder().build();

        handler = new CustomAccessDeniedHandler(
                jsonMapper
        );

        request = new MockHttpServletRequest(
                "GET",
                REQUEST_PATH
        );

        response = new MockHttpServletResponse();
    }

    // ==========================================
    // HTTP status and error response tests
    // ==========================================

    @Test
    @DisplayName("DENIED-001: Access denied returns HTTP 403")
    void returns403() throws Exception {

        handle();

        assertEquals(
                HttpStatus.FORBIDDEN.value(),
                response.getStatus()
        );
    }

    @Test
    @DisplayName("DENIED-002: Response contains ACCESS_DENIED code")
    void correctCode() throws Exception {

        handle();

        JsonNode body = readBody();

        assertEquals(
                "ACCESS_DENIED",
                body.get("code").asText()
        );

        assertEquals(
                403,
                body.get("status").asInt()
        );

        assertEquals(
                "Forbidden",
                body.get("error").asText()
        );
    }

    @Test
    @DisplayName("DENIED-003: Response contains generic error message")
    void genericMessage() throws Exception {

        handle();

        assertEquals(
                EXPECTED_MESSAGE,
                readBody().get("message").asText()
        );
    }

    // ==========================================
    // HTTP response configuration tests
    // ==========================================

    @Test
    @DisplayName("DENIED-004: Response uses JSON content type")
    void jsonContent() throws Exception {

        handle();

        String contentType =
                response.getContentType();

        assertNotNull(contentType);

        assertTrue(
                MediaType.APPLICATION_JSON.isCompatibleWith(
                        MediaType.parseMediaType(contentType)
                )
        );
    }

    @Test
    @DisplayName("DENIED-005: Response uses UTF-8 encoding")
    void utf8Encoding() throws Exception {

        handle();

        assertEquals(
                StandardCharsets.UTF_8.name(),
                response.getCharacterEncoding()
        );
    }

    @Test
    @DisplayName("DENIED-006: Response prevents caching")
    void noCache() throws Exception {

        handle();

        assertEquals(
                "no-store",
                response.getHeader(
                        HttpHeaders.CACHE_CONTROL
                )
        );
    }

    // ==========================================
    // Standardized JSON response tests
    // ==========================================

    @Test
    @DisplayName("DENIED-007: Response contains standardized JSON fields")
    void jsonFields() throws Exception {

        Instant before = Instant.now();

        handle();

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
                403,
                body.get("status").asInt()
        );

        assertEquals(
                "Forbidden",
                body.get("error").asText()
        );

        assertEquals(
                "ACCESS_DENIED",
                body.get("code").asText()
        );

        assertEquals(
                EXPECTED_MESSAGE,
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
    @DisplayName("DENIED-008: Request path excludes query parameters")
    void correctPath() throws Exception {

        String customPath =
                "/api/v1/admin/users";

        request.setRequestURI(customPath);

        request.setQueryString(
                "example=private-test-value"
        );

        handle();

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
    @DisplayName("DENIED-009: Sensitive exception details are not exposed")
    void noDataLeak() throws Exception {

        AccessDeniedException exception =
                new AccessDeniedException(
                        SENSITIVE_DETAILS,
                        new IllegalStateException(
                                "internal-cause-details"
                        )
                );

        handler.handle(
                request,
                response,
                exception
        );

        String body =
                response.getContentAsString();

        assertFalse(
                body.contains(SENSITIVE_DETAILS)
        );

        assertFalse(
                body.contains("internal-cause-details")
        );

        assertFalse(
                body.contains("passwordHash")
        );

        assertFalse(
                body.contains("stackTrace")
        );

        assertFalse(
                body.contains(
                        AccessDeniedException.class.getName()
                )
        );

        assertFalse(
                body.contains(
                        IllegalStateException.class.getName()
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

                assertFalse(
                        headerValue.contains(
                                "internal-cause-details"
                        )
                );
            }
        }
    }

    @Test
    @DisplayName("DENIED-010: Response does not add authentication challenge")
    void noChallenge() throws Exception {

        handle();

        assertNull(
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    // ==========================================
    // Defensive behavior tests
    // ==========================================

    @Test
    @DisplayName("DENIED-011: Already committed response remains unchanged")
    void committedResponse() throws Exception {

        response.setStatus(
                HttpStatus.OK.value()
        );

        response.setContentType(
                MediaType.TEXT_PLAIN_VALUE
        );

        response.setHeader(
                "X-Test-Header",
                "existing-value"
        );

        response.getWriter().write(
                "existing-response"
        );

        response.flushBuffer();

        assertTrue(response.isCommitted());

        handle();

        assertEquals(
                HttpStatus.OK.value(),
                response.getStatus()
        );

        assertEquals(
                "existing-response",
                response.getContentAsString()
        );

        assertEquals(
                MediaType.TEXT_PLAIN_VALUE,
                response.getContentType()
        );

        assertEquals(
                "existing-value",
                response.getHeader("X-Test-Header")
        );

        assertNull(
                response.getHeader(
                        HttpHeaders.CACHE_CONTROL
                )
        );

        assertNull(
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    @DisplayName("DENIED-012: Null JSON mapper is rejected")
    void nullMapper() {

        NullPointerException exception =
                assertThrows(
                        NullPointerException.class,
                        () -> new CustomAccessDeniedHandler(null)
                );

        assertEquals(
                "JSON mapper is required",
                exception.getMessage()
        );
    }

    // ==========================================
    // Test helpers
    // ==========================================

    private void handle() throws Exception {

        handler.handle(
                request,
                response,
                new AccessDeniedException(
                        SENSITIVE_DETAILS
                )
        );
    }

    private JsonNode readBody() throws Exception {

        return jsonMapper.readTree(
                response.getContentAsByteArray()
        );
    }
}