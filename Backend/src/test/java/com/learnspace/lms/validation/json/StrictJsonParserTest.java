package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.exception.InvalidRequestException;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StrictJsonParserTest {

    private static final Set<String> ALLOWED_FIELDS =
            Set.of("title", "description", "sortOrder");

    private JsonNode parse(String body) {

        return StrictJsonParser.parseObject(
                body,
                ALLOWED_FIELDS
        );
    }

    @Test
    void distinguishesDecodedNulFromLiteralEscapeAndNullableFields() {
        JsonNode root = parse("{\"title\":\"A\\u0000B\",\"description\":null}");
        assertThrows(InvalidRequestException.class, () -> StrictJsonParser.requiredString(root, "title"));
        assertNull(StrictJsonParser.optionalString(root, "description"));
        assertTrue(StrictJsonParser.patchString(root, "description").isExplicitNull());
        JsonNode literal = parse("{\"title\":\"A\\\\u0000B\"}");
        assertEquals("A\\u0000B", StrictJsonParser.requiredString(literal, "title"));
    }

    @Test
    void shouldParseValidJsonObject() {

        JsonNode root = parse("""
                {
                    "title": "Introduction",
                    "sortOrder": 1
                }
                """);

        assertTrue(root.isObject());

        assertEquals(
                "Introduction",
                StrictJsonParser.requiredString(root, "title")
        );

        assertEquals(
                1,
                StrictJsonParser.requiredInteger(root, "sortOrder")
        );
    }

    @Test
    void shouldRejectNullRequestBody() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse(null)
        );
    }

    @Test
    void shouldRejectEmptyRequestBody() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("")
        );
    }

    @Test
    void shouldRejectBlankRequestBody() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("   ")
        );
    }

    @Test
    void shouldRejectMalformedJson() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("{\"title\":")
        );
    }

    @Test
    void shouldRejectJsonArray() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("[]")
        );
    }

    @Test
    void shouldRejectJsonString() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("\"Introduction\"")
        );
    }

    @Test
    void shouldRejectJsonNumber() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("123")
        );
    }

    @Test
    void shouldRejectJsonBoolean() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("true")
        );
    }

    @Test
    void shouldRejectJsonNull() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("null")
        );
    }

    @Test
    void shouldRejectUnknownField() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("""
                        {"unknown": "value"}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedIdField() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("""
                        {"id": 100}
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("""
                        {
                            "title": "First",
                            "title": "Second"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectTrailingJsonObject() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("{} {}")
        );
    }

    @Test
    void shouldRejectTrailingJsonValue() {

        assertThrows(
                InvalidRequestException.class,
                () -> parse("{} true")
        );
    }

    @Test
    void shouldRejectEmptyPatch() {

        JsonNode root = parse("{}");

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requireNonEmptyPatch(root)
        );
    }

    @Test
    void shouldAcceptNonEmptyPatch() {

        JsonNode root = parse("""
                {"title": "Updated"}
                """);

        assertDoesNotThrow(
                () -> StrictJsonParser.requireNonEmptyPatch(root)
        );
    }

    @Test
    void shouldReadRequiredString() {

        JsonNode root = parse("""
                {"title": "Module One"}
                """);

        assertEquals(
                "Module One",
                StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldRejectMissingRequiredString() {

        JsonNode root = parse("{}");

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldRejectNullRequiredString() {

        JsonNode root = parse("""
                {"title": null}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldRejectNumericStringField() {

        JsonNode root = parse("""
                {"title": 123}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldRejectBooleanStringField() {

        JsonNode root = parse("""
                {"title": true}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldRejectArrayStringField() {

        JsonNode root = parse("""
                {"title": []}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldRejectObjectStringField() {

        JsonNode root = parse("""
                {"title": {}}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredString(root, "title")
        );
    }

    @Test
    void shouldReturnNullForMissingOptionalString() {

        JsonNode root = parse("{}");

        assertNull(
                StrictJsonParser.optionalString(root, "description")
        );
    }

    @Test
    void shouldReturnNullForExplicitNullOptionalString() {

        JsonNode root = parse("""
                {"description": null}
                """);

        assertNull(
                StrictJsonParser.optionalString(root, "description")
        );
    }

    @Test
    void shouldReadOptionalString() {

        JsonNode root = parse("""
                {"description": "Module description"}
                """);

        assertEquals(
                "Module description",
                StrictJsonParser.optionalString(root, "description")
        );
    }

    @Test
    void shouldRejectInvalidOptionalStringType() {

        JsonNode root = parse("""
                {"description": false}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.optionalString(
                        root,
                        "description"
                )
        );
    }

    @Test
    void shouldReadRequiredInteger() {

        JsonNode root = parse("""
                {"sortOrder": 5}
                """);

        assertEquals(
                5,
                StrictJsonParser.requiredInteger(root, "sortOrder")
        );
    }

    @Test
    void shouldRejectMissingRequiredInteger() {

        JsonNode root = parse("{}");

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectNullRequiredInteger() {

        JsonNode root = parse("""
                {"sortOrder": null}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectStringInteger() {

        JsonNode root = parse("""
                {"sortOrder": "5"}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectDecimalInteger() {

        JsonNode root = parse("""
                {"sortOrder": 5.5}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectBooleanInteger() {

        JsonNode root = parse("""
                {"sortOrder": true}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectIntegerOverflow() {

        JsonNode root = parse("""
                {"sortOrder": 2147483648}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectIntegerUnderflow() {

        JsonNode root = parse("""
                {"sortOrder": -2147483649}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldAcceptMaximumInteger() {

        JsonNode root = parse("""
                {"sortOrder": 2147483647}
                """);

        assertEquals(
                Integer.MAX_VALUE,
                StrictJsonParser.requiredInteger(root, "sortOrder")
        );
    }

    @Test
    void shouldAcceptMinimumInteger() {

        JsonNode root = parse("""
                {"sortOrder": -2147483648}
                """);

        assertEquals(
                Integer.MIN_VALUE,
                StrictJsonParser.requiredInteger(root, "sortOrder")
        );
    }

    @Test
    void shouldUseDefaultForMissingInteger() {

        JsonNode root = parse("{}");

        assertEquals(
                0,
                StrictJsonParser.integerOrDefault(
                        root,
                        "sortOrder",
                        0
                )
        );
    }

    @Test
    void shouldReadProvidedIntegerInsteadOfDefault() {

        JsonNode root = parse("""
                {"sortOrder": 10}
                """);

        assertEquals(
                10,
                StrictJsonParser.integerOrDefault(
                        root,
                        "sortOrder",
                        0
                )
        );
    }

    @Test
    void shouldRejectExplicitNullInsteadOfUsingDefault() {

        JsonNode root = parse("""
                {"sortOrder": null}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.integerOrDefault(
                        root,
                        "sortOrder",
                        0
                )
        );
    }

    @Test
    void shouldPreserveAbsentPatchString() {

        JsonNode root = parse("{}");

        PatchField<String> field =
                StrictJsonParser.patchString(root, "title");

        assertTrue(field.isAbsent());
        assertFalse(field.present());
        assertNull(field.value());
    }

    @Test
    void shouldPreserveExplicitNullPatchString() {

        JsonNode root = parse("""
                {"description": null}
                """);

        PatchField<String> field =
                StrictJsonParser.patchString(root, "description");

        assertTrue(field.present());
        assertTrue(field.isExplicitNull());
        assertNull(field.value());
    }

    @Test
    void shouldPr9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8() {

        JsonNode root = parse("""
                {"title": "Updated title"}
                """);

        PatchField<String> field =
                StrictJsonParser.patchString(root, "title");

        assertTrue(field.present());
        assertTrue(field.hasValue());
        assertEquals("Updated title", field.value());
    }

    @Test
    void shouldRejectInvalidPatchStringType() {

        JsonNode root = parse("""
                {"title": 123}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.patchString(root, "title")
        );
    }

    @Test
    void shouldPreserveAbsentPatchInteger() {

        JsonNode root = parse("{}");

        PatchField<Integer> field =
                StrictJsonParser.patchInteger(root, "sortOrder");

        assertTrue(field.isAbsent());
        assertFalse(field.present());
        assertNull(field.value());
    }

    @Test
    void shouldPreserveExplicitNullPatchInteger() {

        JsonNode root = parse("""
                {"sortOrder": null}
                """);

        PatchField<Integer> field =
                StrictJsonParser.patchInteger(root, "sortOrder");

        assertTrue(field.present());
        assertTrue(field.isExplicitNull());
        assertNull(field.value());
    }

    @Test
    void shouldPreserveProvidedPatchInteger() {

        JsonNode root = parse("""
                {"sortOrder": 7}
                """);

        PatchField<Integer> field =
                StrictJsonParser.patchInteger(root, "sortOrder");

        assertTrue(field.present());
        assertTrue(field.hasValue());
        assertEquals(7, field.value());
    }

    @Test
    void shouldRejectInvalidPatchIntegerType() {

        JsonNode root = parse("""
                {"sortOrder": "7"}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.patchInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    @Test
    void shouldRejectPatchIntegerOverflow() {

        JsonNode root = parse("""
                {"sortOrder": 2147483648}
                """);

        assertThrows(
                InvalidRequestException.class,
                () -> StrictJsonParser.patchInteger(
                        root,
                        "sortOrder"
                )
        );
    }
}
