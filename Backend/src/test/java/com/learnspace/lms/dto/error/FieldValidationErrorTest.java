package com.learnspace.lms.dto.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FieldValidationErrorTest {

    private static final String FIELD =
            "email";

    private static final String MESSAGE =
            "Email address is invalid";

    // ==========================================
    // Valid construction tests
    // ==========================================

    @Test
    @DisplayName("FIELD-ERR-001: Valid field error preserves values")
    void validError() {

        FieldValidationError error =
                new FieldValidationError(
                        FIELD,
                        MESSAGE
                );

        assertEquals(
                FIELD,
                error.field()
        );

        assertEquals(
                MESSAGE,
                error.message()
        );
    }

    @Test
    @DisplayName("FIELD-ERR-002: Nested field names are supported")
    void nestedField() {

        FieldValidationError error =
                new FieldValidationError(
                        "user.profile.email",
                        MESSAGE
                );

        assertEquals(
                "user.profile.email",
                error.field()
        );

        assertEquals(
                MESSAGE,
                error.message()
        );
    }

    @Test
    @DisplayName("FIELD-ERR-003: Indexed field names are supported")
    void indexedField() {

        FieldValidationError error =
                new FieldValidationError(
                        "items[0].name",
                        "Name is required"
                );

        assertEquals(
                "items[0].name",
                error.field()
        );

        assertEquals(
                "Name is required",
                error.message()
        );
    }

    // ==========================================
    // Null validation tests
    // ==========================================

    @Test
    @DisplayName("FIELD-ERR-004: Null field name is rejected")
    void nullField() {

        NullPointerException exception =
                assertThrows(
                        NullPointerException.class,
                        () -> new FieldValidationError(
                                null,
                                MESSAGE
                        )
                );

        assertEquals(
                "Field name is required",
                exception.getMessage()
        );
    }

    @Test
    @DisplayName("FIELD-ERR-005: Null validation message is rejected")
    void nullMessage() {

        NullPointerException exception =
                assertThrows(
                        NullPointerException.class,
                        () -> new FieldValidationError(
                                FIELD,
                                null
                        )
                );

        assertEquals(
                "Validation message is required",
                exception.getMessage()
        );
    }

    // ==========================================
    // Blank validation tests
    // ==========================================

    @Test
    @DisplayName("FIELD-ERR-006: Blank field name is rejected")
    void blankField() {

        for (String value : blankValues()) {

            IllegalArgumentException exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> new FieldValidationError(
                                    value,
                                    MESSAGE
                            )
                    );

            assertEquals(
                    "Field name must not be blank",
                    exception.getMessage()
            );
        }
    }

    @Test
    @DisplayName("FIELD-ERR-007: Blank validation message is rejected")
    void blankMessage() {

        for (String value : blankValues()) {

            IllegalArgumentException exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> new FieldValidationError(
                                    FIELD,
                                    value
                            )
                    );

            assertEquals(
                    "Validation message must not be blank",
                    exception.getMessage()
            );
        }
    }

    // ==========================================
    // Record behavior tests
    // ==========================================

    @Test
    @DisplayName("FIELD-ERR-008: Equal records have equal hash codes")
    void equalRecords() {

        FieldValidationError first =
                new FieldValidationError(
                        FIELD,
                        MESSAGE
                );

        FieldValidationError second =
                new FieldValidationError(
                        FIELD,
                        MESSAGE
                );

        assertEquals(first, second);

        assertEquals(
                first.hashCode(),
                second.hashCode()
        );
    }

    @Test
    @DisplayName("FIELD-ERR-009: Different records are not equal")
    void differentRecords() {

        FieldValidationError first =
                new FieldValidationError(
                        FIELD,
                        MESSAGE
                );

        FieldValidationError second =
                new FieldValidationError(
                        "password",
                        MESSAGE
                );

        FieldValidationError third =
                new FieldValidationError(
                        FIELD,
                        "Email is required"
                );

        assertNotEquals(first, second);

        assertNotEquals(first, third);
    }

    // ==========================================
    // JSON serialization tests
    // ==========================================

    @Test
    @DisplayName("FIELD-ERR-010: JSON contains only field and message")
    void jsonShape() throws Exception {

        JsonMapper mapper =
                JsonMapper.builder().build();

        FieldValidationError error =
                new FieldValidationError(
                        FIELD,
                        MESSAGE
                );

        byte[] json =
                mapper.writeValueAsBytes(error);

        JsonNode body =
                mapper.readTree(json);

        assertTrue(body.isObject());

        assertEquals(2, body.size());

        assertEquals(
                FIELD,
                body.get("field").asText()
        );

        assertEquals(
                MESSAGE,
                body.get("message").asText()
        );

        assertFalse(body.has("rejectedValue"));

        assertFalse(body.has("password"));

        assertFalse(body.has("passwordHash"));

        assertFalse(body.has("exception"));

        assertFalse(body.has("stackTrace"));
    }

    // ==========================================
    // Test helper
    // ==========================================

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