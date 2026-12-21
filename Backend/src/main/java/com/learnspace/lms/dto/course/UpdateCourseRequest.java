package com.learnspace.lms.dto.course;

import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.validation.HttpUrlValidator;

import jakarta.validation.constraints.AssertTrue;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Presence-aware request DTO for updating a course.
 *
 * Omitted fields preserve existing values.
 * Explicit null values clear nullable fields.
 */
public record UpdateCourseRequest(

        PatchField<String> courseCode,

        PatchField<String> title,

        PatchField<String> description,

        PatchField<String> thumbnailUrl

) {

    private static final Pattern COURSE_CODE_PATTERN =
            Pattern.compile("^[A-Z0-9][A-Z0-9_-]{0,49}$");

    private static final HttpUrlValidator URL_VALIDATOR =
            new HttpUrlValidator();

    /**
     * Validates field wrappers and normalizes supplied values.
     */
    public UpdateCourseRequest {

        Objects.requireNonNull(
                courseCode,
                "Course code PATCH field is required."
        );

        Objects.requireNonNull(
                title,
                "Title PATCH field is required."
        );

        Objects.requireNonNull(
                description,
                "Description PATCH field is required."
        );

        Objects.requireNonNull(
                thumbnailUrl,
                "Thumbnail URL PATCH field is required."
        );

        if (courseCode.hasValue()) {

            courseCode = PatchField.of(
                    courseCode.value()
                            .strip()
                            .toUpperCase(Locale.ROOT)
            );
        }

        if (title.hasValue()) {

            title = PatchField.of(
                    title.value().strip()
            );
        }

        if (thumbnailUrl.hasValue()) {

            thumbnailUrl = PatchField.of(
                    thumbnailUrl.value().strip()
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

        return courseCode.present()
                || title.present()
                || description.present()
                || thumbnailUrl.present();
    }

    /**
     * Validates the course code when explicitly supplied.
     */
    @AssertTrue(
            message = "Course code must be non-null, contain only letters, numbers, hyphens and underscores, start with a letter or number, and not exceed 50 characters."
    )
    public boolean isCourseCodeValid() {

        if (courseCode.isAbsent()) {
            return true;
        }

        if (courseCode.isExplicitNull()) {
            return false;
        }

        return COURSE_CODE_PATTERN
                .matcher(courseCode.value())
                .matches();
    }

    /**
     * Validates the title when explicitly supplied.
     */
    @AssertTrue(
            message = "Course title must be non-blank and must not exceed 255 characters."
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
     * Validates the optional course description.
     */
    @AssertTrue(
            message = "Course description must not exceed 10000 characters."
    )
    public boolean isDescriptionValid() {

        if (!description.hasValue()) {
            return true;
        }

        return description.value().length() <= 10000;
    }

    /**
     * Validates the optional thumbnail URL.
     */
    @AssertTrue(
            message = "Thumbnail URL must be a valid HTTP or HTTPS URL and must not exceed 2048 characters."
    )
    public boolean isThumbnailUrlValid() {

        if (!thumbnailUrl.hasValue()) {
            return true;
        }

        return URL_VALIDATOR.isValid(
                thumbnailUrl.value(),
                null
        );
    }

    /**
     * Prevents request content from appearing in logs.
     */
    @Override
    public String toString() {

        return "UpdateCourseRequest[redacted]";
    }
}