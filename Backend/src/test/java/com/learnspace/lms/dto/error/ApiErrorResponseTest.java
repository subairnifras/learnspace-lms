package com.learnspace.lms.dto.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApiErrorResponseTest {

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-16T12:00:00Z");

    private static final int STATUS = 400;

    private static final String ERROR =
            "Bad Request";

    private static final String CODE =
            "VALIDATION_ERROR";

    private static final String MESSAGE =
            "Request validation failed";

    private static final String PATH =
            "/api/v1/auth/register";

    private static final FieldValidationError FIELD_ERROR =
            new FieldValidationError(
                    "email",
                    "Email address is invalid"
            );

    // ==========================================
    // Valid construction tests
    // ==========================================

    @Test
    @DisplayName("API-ERR-001: Valid response preserves all fields")
    void validResponse() {

        ApiErrorResponse response =
                createResponse(List.of(FIELD_ERROR));

        assertEquals(TIMESTAMP, response.timestamp());

        assertEquals(STATUS, response.status());

        assertEquals(ERROR, response.error());

        assertEquals(CODE, response.code());

        assertEquals(MESSAGE, response.message());

        assertEquals(PATH, response.path());

        assertEquals(
                List.of(FIELD_ERROR),
                response.fieldErrors()
        );
    }

    @Test
    @DisplayName("API-ERR-002: Constructor generates timestamp")
    void autoTimestamp() {

        Instant before = Instant.now();

        ApiErrorResponse response =
                new ApiErrorResponse(
                        STATUS,
                        ERROR,
                        CODE,
                        MESSAGE,
                        PATH
                );

        Instant after = Instant.now();

        assertNotNull(response.timestamp());

        assertFalse(
                response.timestamp().isBefore(before)
        );

        assertFalse(
                response.timestamp().isAfter(after)
        );
    }

    @Test
    @DisplayName("API-ERR-003: Constructor defaults to empty field errors")
    void defaultErrors() {

        ApiErrorResponse response =
                new ApiErrorResponse(
                        STATUS,
                        ERROR,
                        CODE,
                        MESSAGE,
                        PATH
                );

        assertNotNull(response.fieldErrors());

        assertTrue(response.fieldErrors().isEmpty());
    }

    @Test
    @DisplayName("API-ERR-004: Constructor accepts field errors")
    void suppliedErrors() {

        Instant before = Instant.now();

        ApiErrorResponse response =
                new ApiErrorResponse(
                        STATUS,
                        ERROR,
                        CODE,
                        MESSAGE,
                        PATH,
                        List.of(FIELD_ERROR)
                );

        Instant after = Instant.now();

        assertEquals(
                List.of(FIELD_ERROR),
                response.fieldErrors()
        );

        assertFalse(
                response.timestamp().isBefore(before)
        );

        assertFalse(
                response.timestamp().isAfter(after)
        );
    }

    // ==========================================
    // HTTP status validation tests
    // ==========================================

    @Test
    @DisplayName("API-ERR-005: Minimum error status 400 is accepted")
    void minStatus() {

        assertEquals(
                400,
                withStatus(400).status()
        );
    }

    @Test
    @DisplayName("API-ERR-006: Maximum error status 599 is accepted")
    void maxStatus() {

        assertEquals(
                599,
                withStatus(599).status()
        );
    }

    @Test
    @DisplayName("API-ERR-007: Status below 400 is rejected")
    void lowStatus() {

        int[] invalidStatuses = {
                -1, 0, 100, 200, 201, 301, 399
        };

        for (int status : invalidStatuses) {

            IllegalArgumentException exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> withStatus(status)
                    );

            assertEquals(
                    "HTTP error status must be between 400 and 599",
                    exception.getMessage()
            );
        }
    }

    @Test
    @DisplayName("API-ERR-008: Status above 599 is rejected")
    void highStatus() {

        int[] invalidStatuses = {
                600, 999, Integer.MAX_VALUE
        };

        for (int status : invalidStatuses) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> withStatus(status)
            );
        }
    }

    // ==========================================
    // Null field validation tests
    // ==========================================

    @Test
    @DisplayName("API-ERR-009: Null timestamp is rejected")
    void nullTime() {

        assertThrows(
                NullPointerException.class,
                () -> new ApiErrorResponse(
                        null,
                        STATUS,
                        ERROR,
                        CODE,
                        MESSAGE,
                        PATH,
                        List.of()
                )
        );
    }

    @Test
    @DisplayName("API-ERR-010: Null error description is rejected")
    void nullError() {

        assertThrows(
                NullPointerException.class,
                () -> new ApiErrorResponse(
                        STATUS,
                        null,
                        CODE,
                        MESSAGE,
                        PATH
                )
        );
    }

    @Test
    @DisplayName("API-ERR-011: Null error code is rejected")
    void nullCode() {

        assertThrows(
                NullPointerException.class,
                () -> new ApiErrorResponse(
                        STATUS,
                        ERROR,
                        null,
                        MESSAGE,
                        PATH
                )
        );
    }

    @Test
    @DisplayName("API-ERR-012: Null error message is rejected")
    void nullMessage() {

        assertThrows(
                NullPointerException.class,
                () -> new ApiErrorResponse(
                        STATUS,
                        ERROR,
                        CODE,
                        null,
                        PATH
                )
        );
    }

    @Test
    @DisplayName("API-ERR-013: Null request path is rejected")
    void nullPath() {

        assertThrows(
                NullPointerException.class,
                () -> new ApiErrorResponse(
                        STATUS,
                        ERROR,
                        CODE,
                        MESSAGE,
                        null
                )
        );
    }

    // ==========================================
    // Blank field validation tests
    // ==========================================

    @Test
    @DisplayName("API-ERR-014: Blank error description is rejected")
    void blankError() {

        for (String value : blankValues()) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new ApiErrorResponse(
                            STATUS,
                            value,
                            CODE,
                            MESSAGE,
                            PATH
                    )
            );
        }
    }

    @Test
    @DisplayName("API-ERR-015: Blank error code is rejected")
    void blankCode() {

        for (String value : blankValues()) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new ApiErrorResponse(
                            STATUS,
                            ERROR,
                            value,
                            MESSAGE,
                            PATH
                    )
            );
        }
    }

    @Test
    @DisplayName("API-ERR-016: Blank error message is rejected")
    void blankMessage() {

        for (String value : blankValues()) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new ApiErrorResponse(
                            STATUS,
                            ERROR,
                            CODE,
                            value,
                            PATH
                    )
            );
        }
    }

    @Test
    @DisplayName("API-ERR-017: Blank request path is rejected")
    void blankPath() {

        for (String value : blankValues()) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new ApiErrorResponse(
                            STATUS,
                            ERROR,
                            CODE,
                            MESSAGE,
                            value
                    )
            );
        }
    }

    // ==========================================
    // Collection safety tests
    // ==========================================

    @Test
    @DisplayName("API-ERR-018: Null field error list becomes empty")
    void nullList() {

        ApiErrorResponse response =
                createResponse(null);

        assertNotNull(response.fieldErrors());

        assertTrue(response.fieldErrors().isEmpty());
    }

    @Test
    @DisplayName("API-ERR-019: Empty field error list is accepted")
    void emptyList() {

        ApiErrorResponse response =
                createResponse(List.of());

        assertNotNull(response.fieldErrors());

        assertTrue(response.fieldErrors().isEmpty());
    }

    @Test
    @DisplayName("API-ERR-020: Returned field error list is immutable")
    void immutableList() {

        ApiErrorResponse response =
                createResponse(List.of(FIELD_ERROR));

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.fieldErrors().add(
                        new FieldValidationError(
                                "password",
                                "Password is invalid"
                        )
                )
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.fieldErrors().clear()
        );

        assertEquals(
                List.of(FIELD_ERROR),
                response.fieldErrors()
        );
    }

    @Test
    @DisplayName("API-ERR-021: Original list changes do not affect response")
    void copiedList() {

        List<FieldValidationError> original =
                new ArrayList<>();

        original.add(FIELD_ERROR);

        ApiErrorResponse response =
                createResponse(original);

        original.clear();

        original.add(
                new FieldValidationError(
                        "password",
                        "Password is invalid"
                )
        );

        assertEquals(
                List.of(FIELD_ERROR),
                response.fieldErrors()
        );
    }

    @Test
    @DisplayName("API-ERR-022: Null field error elements are rejected")
    void nullElement() {

        List<FieldValidationError> errors =
                Arrays.asList(
                        FIELD_ERROR,
                        null
                );

        assertThrows(
                NullPointerException.class,
                () -> createResponse(errors)
        );
    }

    @Test
    @DisplayName("API-ERR-023: Multiple field errors preserve order")
    void errorOrder() {

        FieldValidationError second =
                new FieldValidationError(
                        "password",
                        "Password is invalid"
                );

        FieldValidationError third =
                new FieldValidationError(
                        "firstName",
                        "First name is required"
                );

        List<FieldValidationError> errors =
                List.of(
                        FIELD_ERROR,
                        second,
                        third
                );

        ApiErrorResponse response =
                createResponse(errors);

        assertEquals(
                errors,
                response.fieldErrors()
        );

        assertEquals(
                FIELD_ERROR,
                response.fieldErrors().get(0)
        );

        assertEquals(
                second,
                response.fieldErrors().get(1)
        );

        assertEquals(
                third,
                response.fieldErrors().get(2)
        );
    }

    // ==========================================
    // JSON serialization tests
    // ==========================================

    @Test
    @DisplayName("API-ERR-024: JSON contains standardized error fields")
    void jsonShape() throws Exception {

        JsonMapper mapper =
                JsonMapper.builder().build();

        ApiErrorResponse response =
                createResponse(List.of(FIELD_ERROR));

        byte[] json =
                mapper.writeValueAsBytes(response);

        JsonNode body =
                mapper.readTree(json);

        assertTrue(body.isObject());

        assertEquals(7, body.size());

        assertTrue(body.hasNonNull("timestamp"));

        assertEquals(
                STATUS,
                body.get("status").asInt()
        );

        assertEquals(
                ERROR,
                body.get("error").asText()
        );

        assertEquals(
                CODE,
                body.get("code").asText()
        );

        assertEquals(
                MESSAGE,
                body.get("message").asText()
        );

        assertEquals(
                PATH,
                body.get("path").asText()
        );

        Instant timestamp = mapper.treeToValue(
                body.get("timestamp"),
                Instant.class
        );

        assertEquals(TIMESTAMP, timestamp);

        JsonNode errors =
                body.get("fieldErrors");

        assertTrue(errors.isArray());

        assertEquals(1, errors.size());

        JsonNode fieldError =
                errors.get(0);

        assertEquals(2, fieldError.size());

        assertEquals(
                "email",
                fieldError.get("field").asText()
        );

        assertEquals(
                "Email address is invalid",
                fieldError.get("message").asText()
        );

        assertFalse(body.has("stackTrace"));

        assertFalse(body.has("exception"));

        assertFalse(body.has("passwordHash"));

        assertFalse(fieldError.has("rejectedValue"));
    }

    // ==========================================
    // Test helpers
    // ==========================================

    private ApiErrorResponse createResponse(
            List<FieldValidationError> errors
    ) {

        return new ApiErrorResponse(
                TIMESTAMP,
                STATUS,
                ERROR,
                CODE,
                MESSAGE,
                PATH,
                errors
        );
    }

    private ApiErrorResponse withStatus(int status) {

        return new ApiErrorResponse(
                status,
                ERROR,
                CODE,
                MESSAGE,
                PATH
        );
    }

    private List<String> blankValues() {

        return List.of(
                "",
                " ",
                "   ",
                "\t",
                "\n",
                "\r\n"
        );
    }
}