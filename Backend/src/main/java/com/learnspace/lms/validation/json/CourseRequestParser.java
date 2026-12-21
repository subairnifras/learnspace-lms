package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.course.CreateCourseRequest;
import com.learnspace.lms.dto.course.UpdateCourseRequest;

import tools.jackson.databind.JsonNode;

import java.util.Set;

/**
 * Strict JSON request parser for course management.
 */
public final class CourseRequestParser {

    private static final Set<String> ALLOWED_FIELDS =
            Set.of(
                    "courseCode",
                    "title",
                    "description",
                    "thumbnailUrl"
            );

    private CourseRequestParser() {
    }

    /**
     * Parses a course creation request.
     */
    public static CreateCourseRequest parseCreate(
            String requestBody
    ) {

        JsonNode root = StrictJsonParser.parseObject(
                requestBody,
                ALLOWED_FIELDS
        );

        return new CreateCourseRequest(

                StrictJsonParser.requiredString(
                        root,
                        "courseCode"
                ),

                StrictJsonParser.requiredString(
                        root,
                        "title"
                ),

                StrictJsonParser.optionalString(
                        root,
                        "description"
                ),

                StrictJsonParser.optionalString(
                        root,
                        "thumbnailUrl"
                )
        );
    }

    /**
     * Parses a partial course update request.
     *
     * Preserves omitted fields, explicit null values
     * and supplied values.
     */
    public static UpdateCourseRequest parseUpdate(
            String requestBody
    ) {

        JsonNode root = StrictJsonParser.parseObject(
                requestBody,
                ALLOWED_FIELDS
        );

        StrictJsonParser.requireNonEmptyPatch(root);

        return new UpdateCourseRequest(

                StrictJsonParser.patchString(
                        root,
                        "courseCode"
                ),

                StrictJsonParser.patchString(
                        root,
                        "title"
                ),

                StrictJsonParser.patchString(
                        root,
                        "description"
                ),

                StrictJsonParser.patchString(
                        root,
                        "thumbnailUrl"
                )
        );
    }
}