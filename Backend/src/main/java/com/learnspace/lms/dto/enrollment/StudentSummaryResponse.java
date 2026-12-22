package com.learnspace.lms.dto.enrollment;

import java.util.Objects;

public record StudentSummaryResponse(Long id, String firstName, String lastName) {

    public StudentSummaryResponse {
        Objects.requireNonNull(id, "Student ID is required");
        Objects.requireNonNull(firstName, "First name is required");
        Objects.requireNonNull(lastName, "Last name is required");
        if (id <= 0 || firstName.isBlank() || lastName.isBlank()) {
            throw new IllegalArgumentException("Expected a positive student ID and nonblank names");
        }
    }

    @Override
    public String toString() {
        return "StudentSummaryResponse[redacted]";
    }
}
