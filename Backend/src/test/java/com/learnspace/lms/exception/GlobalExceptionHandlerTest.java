package com.learnspace.lms.exception;

import com.learnspace.lms.dto.error.ApiErrorResponse;
import com.learnspace.lms.dto.error.FieldValidationError;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.mock.web.MockHttpServletRequest;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;

import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private static final String PATH =
            "/api/v1/auth/register";

    private static final String SECRET =
            "internal-sensitive-test-value";

    private GlobalExceptionHandler handler;

    private MockHttpServletRequest request;

    private JsonMapper mapper;

    @BeforeEach
    void setUp() {

        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest(
                "POST",
                PATH
        );

        mapper = JsonMapper.builder().build();
    }

    // ==========================================
    // Exception mapping tests
    // ==========================================

    @Test
    @DisplayName("GLOBAL-ERR-001: Validation failure returns 400")
    void validation400() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidationException(
                        validation(field("email", "Email")),
                        request
                );

        check(
                response,
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed"
        );

        assertEquals(
                List.of(
                        new FieldValidationError(
                                "email",
                                "Email address is invalid"
                        )
                ),
                body(response).fieldErrors()
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-002: Malformed request returns 400")
    void malformed400() {

        HttpMessageNotReadableException exception =
                mock(HttpMessageNotReadableException.class);

        when(exception.getMessage())
                .thenReturn(SECRET);

        ResponseEntity<ApiErrorResponse> response =
                handler.handleMalformedRequest(
                        exception,
                        request
                );

        check(
                response,
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "The request body is missing or invalid"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-003: Invalid credentials return 401")
    void credentials401() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleBadCredentials(
                        new BadCredentialsException(SECRET),
                        request
                );

        check(
                response,
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-004: Authentication failure returns 401")
    void authentication401() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleAuthenticationException(
                        new InsufficientAuthenticationException(
                                SECRET
                        ),
                        request
                );

        check(
                response,
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-005: Access denied returns 403")
    void denied403() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleAccessDenied(
                        new AccessDeniedException(SECRET),
                        request
                );

        check(
                response,
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "You do not have permission to access this resource"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-006: Missing resource returns 404")
    void resource404() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleResourceNotFound(
                        new ResourceNotFoundException(),
                        request
                );

        check(
                response,
                HttpStatus.NOT_FOUND,
                "RESOURCE_NOT_FOUND",
                "The requested resource was not found"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-007: Missing static resource returns 404")
    void static404() {

        NoResourceFoundException exception =
                mock(NoResourceFoundException.class);

        ResponseEntity<ApiErrorResponse> response =
                handler.handleResourceNotFound(
                        exception,
                        request
                );

        check(
                response,
                HttpStatus.NOT_FOUND,
                "RESOURCE_NOT_FOUND",
                "The requested resource was not found"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-008: Unsupported method returns 405")
    void method405() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleMethodNotAllowed(
                        methodException(),
                        request
                );

        check(
                response,
                HttpStatus.METHOD_NOT_ALLOWED,
                "METHOD_NOT_ALLOWED",
                "The HTTP method is not supported for this resource"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-009: Duplicate email returns 409")
    void duplicate409() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleDuplicateEmail(
                        new DuplicateEmailException(),
                        request
                );

        check(
                response,
                HttpStatus.CONFLICT,
                "DUPLICATE_EMAIL",
                "An account with this email already exists"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-010: Unsupported media type returns 415")
    void media415() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnsupportedMediaType(
                        mediaException(),
                        request
                );

        check(
                response,
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE",
                "The request content type is not supported"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-011: Authentication service failure returns 500")
    void service500() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleAuthenticationServiceFailure(
                        new InternalAuthenticationServiceException(
                                SECRET
                        ),
                        request
                );

        check(
                response,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected server error occurred"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-012: Unexpected exception returns 500")
    void unexpected500() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnexpectedException(
                        new IllegalStateException(SECRET),
                        request
                );

        check(
                response,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected server error occurred"
        );
    }

    // ==========================================
    // Safe validation message tests
    // ==========================================

    @Test
    @DisplayName("GLOBAL-ERR-013: Required field messages are safe")
    void requiredMessages() {

        for (String code :
                List.of("NotBlank", "NotEmpty", "NotNull")) {

            checkMessage(
                    code,
                    "This field is required"
            );
        }
    }

    @Test
    @DisplayName("GLOBAL-ERR-014: Email validation message is safe")
    void emailMessage() {

        checkMessage(
                "Email",
                "Email address is invalid"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-015: Size validation message is safe")
    void sizeMessage() {

        checkMessage(
                "Size",
                "Field length is outside the allowed range"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-016: Password validation message is safe")
    void passwordMessage() {

        checkMessage(
                "ValidPassword",
                "Password does not meet the requirements"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-017: Pattern validation message is safe")
    void patternMessage() {

        checkMessage(
                "Pattern",
                "Field format is invalid"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-018: Numeric range messages are safe")
    void rangeMessages() {

        for (String code :
                List.of(
                        "Min",
                        "Max",
                        "DecimalMin",
                        "DecimalMax"
                )) {

            checkMessage(
                    code,
                    "Field value is outside the allowed range"
            );
        }
    }

    @Test
    @DisplayName("GLOBAL-ERR-019: Type mismatch message is safe")
    void typeMessage() {

        checkMessage(
                "typeMismatch",
                "Field value has an invalid type"
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-020: Unknown and null validation codes use fallback")
    void fallbackMessage() {

        checkMessage(
                "UnknownConstraint",
                "Field value is invalid"
        );

        checkMessage(
                null,
                "Field value is invalid"
        );
    }

    // ==========================================
    // Validation collection tests
    // ==========================================

    @Test
    @DisplayName("GLOBAL-ERR-021: Validation errors are sorted")
    void sortedErrors() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidationException(
                        validation(
                                field("password", "ValidPassword"),
                                field("firstName", "NotBlank"),
                                field("email", "NotBlank"),
                                field("email", "Email")
                        ),
                        request
                );

        List<FieldValidationError> expected =
                List.of(
                        new FieldValidationError(
                                "email",
                                "Email address is invalid"
                        ),
                        new FieldValidationError(
                                "email",
                                "This field is required"
                        ),
                        new FieldValidationError(
                                "firstName",
                                "This field is required"
                        ),
                        new FieldValidationError(
                                "password",
                                "Password does not meet the requirements"
                        )
                );

        assertEquals(
                expected,
                body(response).fieldErrors()
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-022: Duplicate field errors are removed")
    void distinctErrors() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidationException(
                        validation(
                                field("email", "NotBlank"),
                                field("email", "NotEmpty"),
                                field("email", "NotNull"),
                                field("email", "Email"),
                                field("email", "Email")
                        ),
                        request
                );

        assertEquals(
                List.of(
                        new FieldValidationError(
                                "email",
                                "Email address is invalid"
                        ),
                        new FieldValidationError(
                                "email",
                                "This field is required"
                        )
                ),
                body(response).fieldErrors()
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-023: Object-level errors do not expose details")
    void objectErrors() {

        BeanPropertyBindingResult result =
                new BeanPropertyBindingResult(
                        new Object(),
                        "request"
                );

        result.addError(
                new ObjectError(
                        "request",
                        SECRET
                )
        );

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult())
                .thenReturn(result);

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidationException(
                        exception,
                        request
                );

        check(
                response,
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed"
        );

        assertTrue(
                body(response).fieldErrors().isEmpty()
        );
    }

    // ==========================================
    // HTTP header preservation tests
    // ==========================================

    @Test
    @DisplayName("GLOBAL-ERR-024: Method response preserves Allow header")
    void allowHeader() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleMethodNotAllowed(
                        methodException(),
                        request
                );

        assertEquals(
                Set.of(
                        HttpMethod.GET,
                        HttpMethod.POST
                ),
                response.getHeaders().getAllow()
        );

        assertEquals(
                "no-store",
                response.getHeaders().getCacheControl()
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-025: Media response preserves Accept header")
    void acceptHeader() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnsupportedMediaType(
                        mediaException(),
                        request
                );

        assertEquals(
                List.of(MediaType.APPLICATION_JSON),
                response.getHeaders().getAccept()
        );

        assertEquals(
                "no-store",
                response.getHeaders().getCacheControl()
        );
    }

    // ==========================================
    // Response structure and security tests
    // ==========================================

    @Test
    @DisplayName("GLOBAL-ERR-026: Response contains a current timestamp")
    void currentTimestamp() {

        Instant before = Instant.now();

        ResponseEntity<ApiErrorResponse> response =
                handler.handleBadCredentials(
                        new BadCredentialsException(SECRET),
                        request
                );

        Instant after = Instant.now();

        Instant timestamp =
                body(response).timestamp();

        assertNotNull(timestamp);

        assertFalse(timestamp.isBefore(before));

        assertFalse(timestamp.isAfter(after));
    }

    @Test
    @DisplayName("GLOBAL-ERR-027: Request path excludes query parameters")
    void requestPath() {

        request.setRequestURI(
                "/api/v1/courses/123"
        );

        request.setQueryString(
                "example=" + SECRET
        );

        ResponseEntity<ApiErrorResponse> response =
                handler.handleResourceNotFound(
                        new ResourceNotFoundException(),
                        request
                );

        assertEquals(
                "/api/v1/courses/123",
                body(response).path()
        );

        assertFalse(
                body(response).path().contains(SECRET)
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-028: JSON uses standardized error structure")
    void jsonShape() throws Exception {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleBadCredentials(
                        new BadCredentialsException(SECRET),
                        request
                );

        JsonNode json = mapper.readTree(
                mapper.writeValueAsBytes(body(response))
        );

        assertTrue(json.isObject());

        assertEquals(7, json.size());

        assertTrue(json.hasNonNull("timestamp"));

        assertEquals(
                401,
                json.get("status").asInt()
        );

        assertEquals(
                "Unauthorized",
                json.get("error").asText()
        );

        assertEquals(
                "INVALID_CREDENTIALS",
                json.get("code").asText()
        );

        assertEquals(
                "Invalid email or password",
                json.get("message").asText()
        );

        assertEquals(
                PATH,
                json.get("path").asText()
        );

        assertTrue(
                json.get("fieldErrors").isArray()
        );

        assertEquals(
                0,
                json.get("fieldErrors").size()
        );

        assertFalse(json.has("exception"));

        assertFalse(json.has("stackTrace"));

        assertFalse(json.has("passwordHash"));
    }

    @Test
    @DisplayName("GLOBAL-ERR-029: Internal exception details are not exposed")
    void noExceptionLeak() throws Exception {

        Exception cause =
                new IllegalArgumentException(
                        "internal-cause-details"
                );

        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnexpectedException(
                        new IllegalStateException(
                                SECRET,
                                cause
                        ),
                        request
                );

        String json = mapper.writeValueAsString(
                body(response)
        );

        assertFalse(json.contains(SECRET));

        assertFalse(
                json.contains("internal-cause-details")
        );

        assertFalse(
                json.contains("IllegalStateException")
        );

        assertFalse(
                json.contains("IllegalArgumentException")
        );

        assertFalse(json.contains("stackTrace"));

        assertFalse(json.contains("passwordHash"));

        response.getHeaders().forEach(
                (name, values) -> values.forEach(
                        value -> {

                            assertFalse(
                                    value.contains(SECRET)
                            );

                            assertFalse(
                                    value.contains(
                                            "internal-cause-details"
                                    )
                            );
                        }
                )
        );
    }

    @Test
    @DisplayName("GLOBAL-ERR-030: Rejected values and raw validation messages are excluded")
    void noValidationLeak() throws Exception {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidationException(
                        validation(
                                field("password", "ValidPassword"),
                                field("email", "Email")
                        ),
                        request
                );

        String json = mapper.writeValueAsString(
                body(response)
        );

        assertFalse(json.contains(SECRET));

        assertFalse(
                json.contains("raw-validation-message")
        );

        assertFalse(json.contains("rejectedValue"));

        assertFalse(json.contains("passwordHash"));

        assertFalse(json.contains("stackTrace"));

        assertEquals(
                List.of(
                        new FieldValidationError(
                                "email",
                                "Email address is invalid"
                        ),
                        new FieldValidationError(
                                "password",
                                "Password does not meet the requirements"
                        )
                ),
                body(response).fieldErrors()
        );
    }

    // ==========================================
    // Test helpers
    // ==========================================

    private ApiErrorResponse body(
            ResponseEntity<ApiErrorResponse> response
    ) {

        assertNotNull(response);

        assertNotNull(response.getBody());

        return response.getBody();
    }

    private void check(
            ResponseEntity<ApiErrorResponse> response,
            HttpStatus status,
            String code,
            String message
    ) {

        ApiErrorResponse error =
                body(response);

        assertEquals(
                status.value(),
                response.getStatusCode().value()
        );

        assertEquals(
                status.value(),
                error.status()
        );

        assertEquals(
                status.getReasonPhrase(),
                error.error()
        );

        assertEquals(
                code,
                error.code()
        );

        assertEquals(
                message,
                error.message()
        );

        assertEquals(
                request.getRequestURI(),
                error.path()
        );

        assertEquals(
                "no-store",
                response.getHeaders().getCacheControl()
        );

        assertNotNull(error.timestamp());

        assertNotNull(error.fieldErrors());

        if (!"VALIDATION_ERROR".equals(code)) {

            assertTrue(
                    error.fieldErrors().isEmpty()
            );
        }
    }

    private FieldError field(
            String name,
            String code
    ) {

        String[] codes =
                code == null
                        ? null
                        : new String[]{code};

        return new FieldError(
                "request",
                name,
                SECRET,
                false,
                codes,
                null,
                "raw-validation-message"
        );
    }

    private MethodArgumentNotValidException validation(
            FieldError... errors
    ) {

        BeanPropertyBindingResult result =
                new BeanPropertyBindingResult(
                        new Object(),
                        "request"
                );

        for (FieldError error : errors) {

            result.addError(error);
        }

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult())
                .thenReturn(result);

        return exception;
    }

    private void checkMessage(
            String code,
            String expected
    ) {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidationException(
                        validation(field("example", code)),
                        request
                );

        assertEquals(
                List.of(
                        new FieldValidationError(
                                "example",
                                expected
                        )
                ),
                body(response).fieldErrors()
        );
    }

    private HttpRequestMethodNotSupportedException methodException() {

        return new HttpRequestMethodNotSupportedException(
                "DELETE",
                List.of("GET", "POST")
        );
    }

    private HttpMediaTypeNotSupportedException mediaException() {

        return new HttpMediaTypeNotSupportedException(
                MediaType.TEXT_PLAIN,
                List.of(MediaType.APPLICATION_JSON)
        );
    }
}
