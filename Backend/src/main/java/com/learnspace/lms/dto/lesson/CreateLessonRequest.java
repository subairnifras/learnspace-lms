package com.learnspace.lms.dto.lesson;

import com.learnspace.lms.validation.ValidHttpUrl;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a lesson within a module.
 *
 * Parent course and module identifiers originate from
 * the request path.
 *
 * Lesson identifiers, publication status and timestamps
 * are controlled by the backend.
 */
public record CreateLessonRequest(

        @NotBlank(
                message = "Lesson title is required."
        )
        @Size(
                max = 255,
                message = "Lesson title must not exceed 255 characters."
        )
        String title,

        @Size(
                max = 100000,
                message = "Lesson content must not exceed 100000 characters."
        )
        String content,

        @Size(
                max = 2048,
                message = "Video URL must not exceed 2048 characters."
        )
        @ValidHttpUrl
        String videoUrl,

        @Size(
                max = 2048,
                message = "Resource URL must not exceed 2048 characters."
        )
        @ValidHttpUrl
        String resourceUrl,

        @NotNull(
                message = "Lesson duration is required."
        )
        @PositiveOrZero(
                message = "Lesson duration must be zero or greater."
        )
        Integer durationMinutes,

        @NotNull(
                message = "Lesson sort order is required."
        )
        @Positive(
                message = "Lesson sort order must be greater than zero."
        )
        Integer sortOrder

) {

    /**
     * Normalizes supplied values before validation.
     *
     * The strict JSON request parser will supply zero
     * when durationMinutes is omitted.
     *
     * Explicit null duration values remain invalid.
     */
    public CreateLessonRequest {

        if (title != null) {
            title = title.strip();
        }

        if (videoUrl != null) {
            videoUrl = videoUrl.strip();
        }

        if (resourceUrl != null) {
            resourceUrl = resourceUrl.strip();
        }
    }

    /**
     * Prevents request content from appearing in logs.
     */
    @Override
    public String toString() {

        return "CreateLessonRequest[redacted]";
    }
}