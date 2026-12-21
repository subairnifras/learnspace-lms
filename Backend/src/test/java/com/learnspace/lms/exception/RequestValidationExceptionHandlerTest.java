package com.learnspace.lms.exception;

import com.learnspace.lms.dto.error.ApiErrorResponse;
import com.learnspace.lms.dto.error.FieldValidationError;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationExceptionHandlerTest {

    private static final String PATH =
            "/api/v1/courses";

    private static final String SECRET =
            "sensitive-internal-information";

    private GlobalExceptionHandler handler;

    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {

        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest(
                "POST",
                PATH
        );
    }

    @Test
    @DisplayName("RVH-001: Request validation returns HTTP 400")
    void requestValidationReturns400() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        new RequestValidationException(
                                List.of(
                                        new FieldValidationError(
                                                "title",
                                                "This field is required"
                                        )
                                )
                        ),
                        request
                );

        check(
                response,
                "VALIDATION_ERROR",
                "Request validation failed"
        );
    }

    @Test
    @DisplayName("RVH-002: Validation field errors are preserved")
    void fieldErrorsArePreserved() {

        List<FieldValidationError> errors =
                List.of(
                        new FieldValidationError(
                                "title",
                                "This field is required"
                        ),
                        new FieldValidationError(
                                "description",
                                "Field length is invalid"
                        )
                );

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        new RequestValidationException(errors),
                        request
                );

        assertEquals(
                errors,
                body(response).fieldErrors()
        );
    }

    @Test
    @DisplayName("RVH-003: Multiple validation errors are supported")
    void multipleFieldErrors() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        new RequestValidationException(
                                List.of(
                                        new FieldValidationError(
                                                "title",
                                                "Title is required"
                                        ),
                                        new FieldValidationError(
                                                "courseCode",
                                                "Course code is invalid"
                                        ),
                                        new FieldValidationError(
                                                "description",
                                                "Description is required"
                                        )
                                )
                        ),
                        request
                );

        assertEquals(
                3,
                body(response).fieldErrors().size()
        );
    }

    @Test
    @DisplayName("RVH-004: Validation response uses no-store")
    void validationResponseNoStore() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        validException(),
                        request
                );

        assertEquals(
                "no-store",
                response.getHeaders().getCacheControl()
        );
    }

    @Test
    @DisplayName("RVH-005: Validation response contains timestamp")
    void validationResponseTimestamp() {

        Instant before = Instant.now();

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        validException(),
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
    @DisplayName("RVH-006: Validation response contains request path")
    void validationResponsePath() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        validException(),
                        request
                );

        assertEquals(
                PATH,
                body(response).path()
        );
    }

    @Test
    @DisplayName("RVH-007: Validation response excludes sensitive information")
    void validationResponseNoSensitiveInformation() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleRequestValidation(
                        validException(),
                        request
                );

        ApiErrorResponse error = body(response);

        String serialized = error.toString();

        assertFalse(serialized.contains(SECRET));

        assertFalse(serialized.contains("passwordHash"));

        assertFalse(serialized.contains("stackTrace"));

        assertFalse(serialized.contains("rejectedValue"));
    }

    @Test
    @DisplayName("RVH-008: Invalid request returns HTTP 400")
    void invalidRequestReturns400() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleInvalidRequest(
                        new InvalidRequestException(),
                        request
                );

        check(
                response,
                "INVALID_REQUEST",
                "The request body is missing or invalid"
        );
    }

    @Test
    @DisplayName("RVH-009: Invalid request contains no field errors")
    void invalidRequestHasNoFieldErrors() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleInvalidRequest(
                        new InvalidRequestException(),
                        request
                );

        assertTrue(
                body(response).fieldErrors().isEmpty()
        );
    }

    @Test
    @DisplayName("RVH-010: Invalid request response uses no-store")
    void invalidRequestNoStore() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleInvalidRequest(
                        new InvalidRequestException(),
                        request
                );

        assertEquals(
                "no-store",
                response.getHeaders().getCacheControl()
        );
    }

    @Test
    @DisplayName("RVH-011: Invalid request response excludes internal details")
    void invalidRequestNoInternalDetails() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleInvalidRequest(
                        new InvalidRequestException(),
                        request
                );

        String serialized = body(response).toString();

        assertFalse(serialized.contains(SECRET));

        assertFalse(serialized.contains("passwordHash"));

        assertFalse(serialized.contains("stackTrace"));
    }

    @Test
    @DisplayName("RVH-012: Invalid request response contains correct path")
    void invalidRequestPath() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleInvalidRequest(
                        new InvalidRequestException(),
                        request
                );

        assertEquals(
                PATH,
                body(response).path()
        );
    }

    private RequestValidationException validException() {

        return new RequestValidationException(
                List.of(
                        new FieldValidationError(
                                "title",
                                "This field is required"
                        )
                )
        );
    }

    private ApiErrorResponse body(
            ResponseEntity<ApiErrorResponse> response
    ) {

        assertNotNull(response);

        assertNotNull(response.getBody());

        return response.getBody();
    }

    private void check(
            ResponseEntity<ApiErrorResponse> response,
            String code,
            String message
    ) {

        ApiErrorResponse error = body(response);

        assertEquals(
                HttpStatus.BAD_REQUEST.value(),
                response.getStatusCode().value()
        );

        assertEquals(
                HttpStatus.BAD_REQUEST.value(),
                error.status()
        );

        assertEquals(
                "Bad Request",
                error.error()
        );

        assertEquals(code, error.code());

        assertEquals(message, error.message());

        assertEquals(PATH, error.path());

        assertNotNull(error.timestamp());

        assertNotNull(error.fieldErrors());

        assertEquals(
                "no-store",
                response.getHeaders().getCacheControl()
        );
    }
}