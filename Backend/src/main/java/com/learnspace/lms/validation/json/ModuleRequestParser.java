package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.module.CreateModuleRequest;
import com.learnspace.lms.dto.module.UpdateModuleRequest;

import tools.jackson.databind.JsonNode;

import java.util.Set;

/**
 * Strict JSON request parser for module management.
 */
public final class ModuleRequestParser {

    private static final Set<String> ALLOWED_FIELDS =
            Set.of(
                    "title",
                    "description",
                    "sortOrder"
            );

    private ModuleRequestParser() {
    }

    /**
     * Parses a module creation request.
     *
     * Required fields:
     * - title
     * - sortOrder
     *
     * Optional nullable field:
     * - description
     */
    public static CreateModuleRequest parseCreate(
            String requestBody
    ) {

        JsonNode root = StrictJsonParser.parseObject(
                requestBody,
                ALLOWED_FIELDS
        );

        return new CreateModuleRequest(

                StrictJsonParser.requiredString(
                        root,
                        "title"
                ),

                StrictJsonParser.optionalString(
                        root,
                        "description"
                ),

                StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    /**
     * Parses a partial module update request.
     *
     * Preserves omitted fields, explicit null values
     * and supplied values.
     *
     * Field-specific validation is performed separately
     * using Jakarta Bean Validation.
     */
    public static UpdateModuleRequest parseUpdate(
            String requestBody
    ) {

        JsonNode root = StrictJsonParser.parseObject(
                requestBody,
                ALLOWED_FIELDS
        );

        StrictJsonParser.requireNonEmptyPatch(root);

        return new UpdateModuleRequest(

                StrictJsonParser.patchString(
                        root,
                        "title"
                ),

                StrictJsonParser.patchString(
                        root,
                        "description"
                ),

                StrictJsonParser.patchInteger(
                        root,
                        "sortOrder"
                )
        );
    }
}