package com.learnspace.lms.dto.lesson;

import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.validation.HttpUrlValidator;

import jakarta.validation.constraints.AssertTrue;

import java.util.Objects;

/**
 * Presence-aware request DTO for updating a lesson.
 *
 * Omitted fields preserve existing values.
 * Explicit null clears nullable fields.
 *
 * Parent identifiers, publication status and timestamps
 * cannot be modified through this request.
 */
public record UpdateLessonRequest(

        PatchField<String> title,

        PatchField<String> content,

        PatchField<String> videoUrl,

        PatchField<String> resourceUrl,

        PatchField<Integer> durationMinutes,

        PatchField<Integer> sortOrder

) {

    private static final HttpUrlValidator URL_VALIDATOR =
            new HttpUrlValidator();

    /**
     * Validates field wrappers and normalizes supplied values.
     */
    public UpdateLessonRequest {

        Objects.requireNonNull(
                title,
                "Title PATCH field is required."
        );

        Objects.requireNonNull(
                content,
                "Content PATCH field is required."
        );

        Objects.requireNonNull(
                videoUrl,
                "Video URL PATCH field is required."
        );

        Objects.requireNonNull(
                resourceUrl,
                "Resource URL PATCH field is required."
        );

        Objects.requireNonNull(
                durationMinutes,
                "Duration PATCH field is required."
        );

        Objects.requireNonNull(
                sortOrder,
                "Sort order PATCH field is required."
        );

        if (title.hasValue()) {

            title = PatchField.of(
                    title.value().strip()
            );
        }

        if (videoUrl.hasValue()) {

            videoUrl = PatchField.of(
                    videoUrl.value().strip()
            );
        }

        if (resourceUrl.hasValue()) {

            resourceUrl = PatchField.of(
                    resourceUrl.value().strip()
            );
        }
    }

    /**
     * Rejects empty PATCH requests.
     */
    @AssertTrue(
            message = "At least one update field must be supplied."
    )
    public boolean isUpdatePresent() {

        return title.present()
                || content.present()
                || videoUrl.present()
                || resourceUrl.present()
                || durationMinutes.present()
                || sortOrder.present();
    }

    /**
     * Validates the lesson title when supplied.
     */
    @AssertTrue(
            message = "Lesson title must be non-blank and must not exceed 255 characters."
    )
    public boolean isTitleValid() {

        if (title.isAbsent()) {
            return true;
        }

        if (title.isExplicitNull()) {
            return false;
        }

        String value = title.value();

        return !value.isBlank()
                && value.length() <= 255;
    }

    /**
     * Validates optional lesson content.
     */
    @AssertTrue(
            message = "Lesson content must not exceed 100000 characters."
    )
    public boolean isContentValid() {

        if (!content.hasValue()) {
            return true;
        }

        return content.value().length() <= 100000;
    }

    /**
     * Validates the optional video URL.
     */
    @AssertTrue(
            message = "Video URL must be a valid HTTP or HTTPS URL and must not exceed 2048 characters."
    )
    public boolean isVideoUrlValid() {

        if (!videoUrl.hasValue()) {
            return true;
        }

        return URL_VALIDATOR.isValid(
                videoUrl.value(),
                null
        );
    }

    /**
     * Validates the optional resource URL.
     */
    @AssertTrue(
            message = "Resource URL must be a valid HTTP or HTTPS URL and must not exceed 2048 characters."
    )
    public boolean isResourceUrlValid() {

        if (!resourceUrl.hasValue()) {
            return true;
        }

        return URL_VALIDATOR.isValid(
                resourceUrl.value(),
                null
        );
    }

    /**
     * Validates the lesson duration when supplied.
     */
    @AssertTrue(
            message = "Lesson duration must be non-null and zero or greater."
    )
    public boolean isDurationMinutesValid() {

        if (durationMinutes.isAbsent()) {
            return true;
        }

        if (durationMinutes.isExplicitNull()) {
            return false;
        }

        return durationMinutes.value() >= 0;
    }

    /**
     * Validates the lesson sort order when supplied.
     */
    @AssertTrue(
            message = "Lesson sort order must be non-null and greater than zero."
    )
    public boolean isSortOrderValid() {

        if (sortOrder.isAbsent()) {
            return true;
        }

        if (sortOrder.isExplicitNull()) {
            return false;
        }

        return sortOrder.value() > 0;
    }

    /**
     * Prevents request content from appearing in logs.
     */
    @Override
    public String toString() {

        return "UpdateLessonRequest[redacted]";
    }
}