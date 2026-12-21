package com.learnspace.lms.dto.course;

import com.learnspace.lms.validation.ValidHttpUrl;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/**
 * Request DTO for creating a new course.
 *
 * Instructor identity, course status, identifiers and
 * timestamps are controlled by the backend.
 */
public record CreateCourseRequest(

        @NotBlank(message = "Course code is required.")
        @Size(
                max = 50,
                message = "Course code must not exceed 50 characters."
        )
        @Pattern(
                regexp = "^[A-Z0-9][A-Z0-9_-]{0,49}$",
                message = "Course code must contain only letters, numbers, hyphens and underscores, and start with a letter or number."
        )
        String courseCode,

        @NotBlank(message = "Course title is required.")
        @Size(
                max = 255,
                message = "Course title must not exceed 255 characters."
        )
        String title,

        @Size(
                max = 10000,
                message = "Course description must not exceed 10000 characters."
        )
        String description,

        @Size(
                max = 2048,
                message = "Thumbnail URL must not exceed 2048 characters."
        )
        @ValidHttpUrl
        String thumbnailUrl

) {

    /**
     * Normalizes course request fields before validation.
     */
    public CreateCourseRequest {

        if (courseCode != null) {
            courseCode = courseCode
                    .strip()
                    .toUpperCase(Locale.ROOT);
        }

        if (title != null) {
            title = title.strip();
        }

        if (thumbnailUrl != null) {
            thumbnailUrl = thumbnailUrl.strip();
        }
    }

    /**
     * Prevents request content from appearing in logs.
     */
    @Override
    public String toString() {
        return "CreateCourseRequest[redacted]";
    }
}