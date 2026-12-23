package com.learnspace.lms.dto.progress;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.learnspace.lms.dto.progress.LessonProgressResponse.State;

import java.util.Objects;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record ResumeResponse(Reason reason, LessonProgressResponse lesson) {
    public enum Reason { LAST_IN_PROGRESS, NEXT_NOT_STARTED, ALL_COMPLETED, NO_PUBLISHED_LESSONS }

    public ResumeResponse {
        Objects.requireNonNull(reason);
        boolean valid = switch (reason) {
            case LAST_IN_PROGRESS -> lesson != null && lesson.state() == State.IN_PROGRESS;
            case NEXT_NOT_STARTED -> lesson != null && lesson.state() == State.NOT_STARTED;
            case ALL_COMPLETED, NO_PUBLISHED_LESSONS -> lesson == null;
        };
        if (!valid) {
            throw new IllegalArgumentException("Resume lesson must match the reason");
        }
    }
}
