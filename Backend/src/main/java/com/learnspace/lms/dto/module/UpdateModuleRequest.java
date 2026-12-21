package com.learnspace.lms.dto.module;

import com.learnspace.lms.dto.common.PatchField;

import jakarta.validation.constraints.AssertTrue;

import java.util.Objects;

/**
 * Presence-aware request DTO for updating a module.
 *
 * Omitted fields preserve existing values.
 * Explicit null clears the optional description.
 * Parent course identity cannot be modified.
 */
public record UpdateModuleRequest(

        PatchField<String> title,

        PatchField<String> description,

        PatchField<Integer> sortOrder

) {

    /**
     * Validates field wrappers and normalizes supplied values.
     */
    public UpdateModuleRequest {

        Objects.requireNonNull(
                title,
                "Title PATCH field is required."
        );

        Objects.requireNonNull(
                description,
                "Description PATCH field is required."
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
    }

    /**
     * Rejects empty PATCH requests.
     */
    @AssertTrue(
            message = "At least one update field must be supplied."
    )
    public boolean isUpdatePresent() {

        return title.present()
                || description.present()
                || sortOrder.present();
    }

    /**
     * Validates the module title when supplied.
     */
    @AssertTrue(
            message = "Module title must be non-blank and must not exceed 255 characters."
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
     * Validates the optional module description.
     */
    @AssertTrue(
            message = "Module description must not exceed 10000 characters."
    )
    public boolean isDescriptionValid() {

        if (!description.hasValue()) {
            return true;
        }

        return description.value().length() <= 10000;
    }

    /**
     * Validates the module sort order when supplied.
     */
    @AssertTrue(
            message = "Module sort order must be non-null and greater than zero."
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

        return "UpdateModuleRequest[redacted]";
    }
}