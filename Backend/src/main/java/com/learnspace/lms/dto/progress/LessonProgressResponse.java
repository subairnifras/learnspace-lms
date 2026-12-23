package com.learnspace.lms.dto.progress;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record LessonProgressResponse(
        long courseId, long moduleId, long lessonId, String lessonTitle,
        State state, Instant completedAt, Instant lastAccessedAt
) {
    public enum State { NOT_STARTED, IN_PROGRESS, COMPLETED }

    public LessonProgressResponse {
        Objects.requireNonNull(state);
        Objects.requireNonNull(lessonTitle);
        if (courseId <= 0 || moduleId <= 0 || lessonId <= 0 || lessonTitle.isBlank()) {
            throw new IllegalArgumentException("Expected positive IDs and a nonblank lesson title");
        }
        if ((state == State.NOT_STARTED) != (lastAccessedAt == null)
                || (state == State.COMPLETED) != (completedAt != null)) {
            throw new IllegalArgumentException("Progress timestamps must match the lesson state");
        }
        if (completedAt != null && completedAt.isAfter(lastAccessedAt)) {
            throw new IllegalArgumentException("Completion cannot follow the last access");
        }
    }

    @JsonProperty("completed")
    public boolean completed() {
        return state == State.COMPLETED;
    }
}
