package com.learnspace.lms.dto.progress;

import com.learnspace.lms.dto.enrollment.StudentSummaryResponse;

import java.util.Objects;

public record StudentProgressResponse(StudentSummaryResponse student, CourseProgressResponse progress) {
    public StudentProgressResponse {
        Objects.requireNonNull(student);
        Objects.requireNonNull(progress);
    }
}
