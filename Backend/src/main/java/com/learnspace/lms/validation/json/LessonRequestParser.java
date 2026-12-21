package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.lesson.CreateLessonRequest;
import com.learnspace.lms.dto.lesson.UpdateLessonRequest;

import tools.jackson.databind.JsonNode;

import java.util.Set;

/**
 * Strict JSON request parser for lesson management.
 */
public final class LessonRequestParser {

    private static final Set<String> ALLOWED_FIELDS =
            Set.of(
                    "title",
                    "content",
                    "videoUrl",
                    "resourceUrl",
                    "durationMinutes",
                    "sortOrder"
            );

    private static final int DEFAULT_DURATION_MINUTES = 0;

    private LessonRequestParser() {
    }

    /**
     * Parses a lesson creation request.
     *
     * Required fields:
     * - title
     * - sortOrder
     *
     * Optional nullable fields:
     * - content
     * - videoUrl
     * - resourceUrl
     *
     * Optional non-null field:
     * - durationMinutes (defaults to zero when omitted)
     */
    public static CreateLessonRequest parseCreate(
            String requestBody
    ) {

        JsonNode root = StrictJsonParser.parseObject(
                requestBody,
                ALLOWED_FIELDS
        );

        return new CreateLessonRequest(

                StrictJsonParser.requiredString(
                        root,
                        "title"
                ),

                StrictJsonParser.optionalString(
                        root,
                        "content"
                ),

                StrictJsonParser.optionalString(
                        root,
                        "videoUrl"
                ),

                StrictJsonParser.optionalString(
                        root,
                        "resourceUrl"
                ),

                StrictJsonParser.integerOrDefault(
                        root,
                        "durationMinutes",
                        DEFAULT_DURATION_MINUTES
                ),

                StrictJsonParser.requiredInteger(
                        root,
                        "sortOrder"
                )
        );
    }

    /**
     * Parses a partial lesson update request.
     *
     * Preserves omitted fields, explicit null values
     * and supplied values.
     *
     * Field-specific validation is performed separately
     * using Jakarta Bean Validation.
     */
    public static UpdateLessonRequest parseUpdate(
            String requestBody
    ) {

        JsonNode root = StrictJsonParser.parseObject(
                requestBody,
                ALLOWED_FIELDS
        );

        StrictJsonParser.requireNonEmptyPatch(root);

        return new UpdateLessonRequest(

                StrictJsonParser.patchString(
                        root,
                        "title"
                ),

                StrictJsonParser.patchString(
                        root,
                        "content"
                ),

                StrictJsonParser.patchString(
                        root,
                        "videoUrl"
                ),

                StrictJsonParser.patchString(
                        root,
                        "resourceUrl"
                ),

                StrictJsonParser.patchInteger(
                        root,
                        "durationMinutes"
                ),

                StrictJsonParser.patchInteger(
                        root,
                        "sortOrder"
                )
        );
    }
}
