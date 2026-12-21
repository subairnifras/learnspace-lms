package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.exception.InvalidRequestException;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;
import java.util.Set;

/**
 * Shared strict JSON request parsing utility.
 *
 * Rejects malformed JSON, duplicate properties,
 * unsupported fields and incompatible field types.
 *
 * Uses an isolated JSON mapper without modifying
 * the application's global Jackson configuration.
 */
public final class StrictJsonParser {

    private static final JsonMapper JSON_MAPPER =
            JsonMapper.builder()
                    .enable(
                            StreamReadFeature
                                    .STRICT_DUPLICATE_DETECTION
                    )
                    .enable(
                            DeserializationFeature
                                    .FAIL_ON_TRAILING_TOKENS
                    )
                    .build();

    private StrictJsonParser() {
    }

    /**
     * Parses a JSON object and rejects unsupported fields.
     */
    public static JsonNode parseObject(
            String requestBody,
            Set<String> allowedFields
    ) {

        Objects.requireNonNull(
                allowedFields,
                "Allowed fields are required."
        );

        if (requestBody == null || requestBody.isBlank()) {

            throw new InvalidRequestException();
        }

        final JsonNode root;

        try {

            root = JSON_MAPPER.readTree(requestBody);

        } catch (JacksonException exception) {

            throw new InvalidRequestException();
        }

        if (root == null || !root.isObject()) {

            throw new InvalidRequestException();
        }

        for (String fieldName : root.propertyNames()) {

            if (!allowedFields.contains(fieldName)) {

                throw new InvalidRequestException();
            }
        }

        return root;
    }

    /**
     * Rejects an empty PATCH request.
     */
    public static void requireNonEmptyPatch(
            JsonNode root
    ) {

        requireObject(root);

        if (root.isEmpty()) {

            throw new InvalidRequestException();
        }
    }

    /**
     * Reads a required, non-null JSON string.
     */
    public static String requiredString(
            JsonNode root,
            String fieldName
    ) {

        JsonNode value = getField(root, fieldName);

        if (value == null || value.isNull()) {

            throw new InvalidRequestException();
        }

        return readString(value);
    }

    /**
     * Reads an optional, nullable JSON string.
     */
    public static String optionalString(
            JsonNode root,
            String fieldName
    ) {

        JsonNode value = getField(root, fieldName);

        if (value == null || value.isNull()) {

            return null;
        }

        return readString(value);
    }

    /**
     * Reads a required, non-null JSON integer.
     */
    public static Integer requiredInteger(
            JsonNode root,
            String fieldName
    ) {

        JsonNode value = getField(root, fieldName);

        if (value == null || value.isNull()) {

            throw new InvalidRequestException();
        }

        return readInteger(value);
    }

    /**
     * Reads an optional integer with a default value.
     *
     * The default is used only when the field is absent.
     * Explicit null is rejected.
     */
    public static Integer integerOrDefault(
            JsonNode root,
            String fieldName,
            int defaultValue
    ) {

        JsonNode value = getField(root, fieldName);

        if (value == null) {

            return defaultValue;
        }

        if (value.isNull()) {

            throw new InvalidRequestException();
        }

        return readInteger(value);
    }

    /**
     * Reads a PATCH string while preserving field presence.
     */
    public static PatchField<String> patchString(
            JsonNode root,
            String fieldName
    ) {

        JsonNode value = getField(root, fieldName);

        if (value == null) {

            return PatchField.absent();
        }

        if (value.isNull()) {

            return PatchField.of(null);
        }

        return PatchField.of(
                readString(value)
        );
    }

    /**
     * Reads a PATCH integer while preserving field presence.
     */
    public static PatchField<Integer> patchInteger(
            JsonNode root,
            String fieldName
    ) {

        JsonNode value = getField(root, fieldName);

        if (value == null) {

            return PatchField.absent();
        }

        if (value.isNull()) {

            return PatchField.of(null);
        }

        return PatchField.of(
                readInteger(value)
        );
    }

    /**
     * Retrieves a field from a valid JSON object.
     */
    private static JsonNode getField(
            JsonNode root,
            String fieldName
    ) {

        requireObject(root);

        Objects.requireNonNull(
                fieldName,
                "Field name is required."
        );

        return root.get(fieldName);
    }

    /**
     * Verifies that the supplied node is a JSON object.
     */
    private static void requireObject(
            JsonNode root
    ) {

        if (root == null || !root.isObject()) {

            throw new InvalidRequestException();
        }
    }

    /**
     * Reads a string without automatic type coercion.
     */
    private static String readString(
            JsonNode value
    ) {

        if (!value.isString()) {

            throw new InvalidRequestException();
        }

        // Check after JSON decoding so escaped NULs cannot reach PostgreSQL text fields.
        String text = value.asString();
        if (text.indexOf('\0') >= 0) {
            throw new InvalidRequestException();
        }
        return text;
    }

    /**
     * Reads a 32-bit integer without automatic coercion.
     */
    private static Integer readInteger(
            JsonNode value
    ) {

        if (!value.isIntegralNumber()
                || !value.canConvertToInt()) {

            throw new InvalidRequestException();
        }

        return value.asInt();
    }
}
