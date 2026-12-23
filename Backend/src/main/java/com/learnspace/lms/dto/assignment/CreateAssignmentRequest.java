package com.learnspace.lms.dto.assignment;

import com.learnspace.lms.entity.AssignmentTitle;
import jakarta.validation.constraints.AssertTrue;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateAssignmentRequest(
        String title,
        String description,
        String instructions,
        Instant dueAt,
        BigDecimal maxMarks
) {
    public CreateAssignmentRequest {
        title = AssignmentTitle.normalize(title);
    }

    @AssertTrue(message = "Title must contain 1 to 255 characters.")
    public boolean isTitleValid() {
        return AssignmentTitle.valid(title);
    }

    @AssertTrue(message = "Description must not contain null characters.")
    public boolean isDescriptionValid() {
        return AssignmentFields.text(description);
    }

    @AssertTrue(message = "Instructions must not contain null characters.")
    public boolean isInstructionsValid() {
        return AssignmentFields.text(instructions);
    }

    @AssertTrue(message = "Deadline is required with at most microsecond precision.")
    public boolean isDueAtValid() {
        return AssignmentFields.deadline(dueAt);
    }

    @AssertTrue(message = "Maximum marks must be between 0.01 and 99999.99 with at most two decimal places.")
    public boolean isMaxMarksValid() {
        return AssignmentFields.marks(maxMarks);
    }

    @Override
    public String toString() {
        return "CreateAssignmentRequest[redacted]";
    }
}
