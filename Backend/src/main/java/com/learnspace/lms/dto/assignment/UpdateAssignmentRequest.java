package com.learnspace.lms.dto.assignment;

import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.entity.AssignmentTitle;
import jakarta.validation.constraints.AssertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record UpdateAssignmentRequest(
        PatchField<String> title,
        PatchField<String> description,
        PatchField<String> instructions,
        PatchField<Instant> dueAt,
        PatchField<BigDecimal> maxMarks
) {
    public UpdateAssignmentRequest {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(instructions, "instructions");
        Objects.requireNonNull(dueAt, "dueAt");
        Objects.requireNonNull(maxMarks, "maxMarks");
        if (title.hasValue()) {
            title = PatchField.of(AssignmentTitle.normalize(title.value()));
        }
    }

    @AssertTrue(message = "At least one update field must be supplied.")
    public boolean isUpdatePresent() {
        return title.present() || description.present() || instructions.present()
                || dueAt.present() || maxMarks.present();
    }

    @AssertTrue(message = "Title must contain 1 to 255 characters.")
    public boolean isTitleValid() {
        return title.isAbsent() || AssignmentTitle.valid(title.value());
    }

    @AssertTrue(message = "Description must not contain null characters.")
    public boolean isDescriptionValid() {
        return AssignmentFields.text(description.value());
    }

    @AssertTrue(message = "Instructions must not contain null characters.")
    public boolean isInstructionsValid() {
        return AssignmentFields.text(instructions.value());
    }

    @AssertTrue(message = "Deadline is required with at most microsecond precision.")
    public boolean isDueAtValid() {
        return dueAt.isAbsent() || AssignmentFields.deadline(dueAt.value());
    }

    @AssertTrue(message = "Maximum marks must be between 0.01 and 99999.99 with at most two decimal places.")
    public boolean isMaxMarksValid() {
        return maxMarks.isAbsent() || AssignmentFields.marks(maxMarks.value());
    }

    @Override
    public String toString() {
        return "UpdateAssignmentRequest[redacted]";
    }
}
