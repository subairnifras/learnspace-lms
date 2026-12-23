package com.learnspace.lms.service;

import com.learnspace.lms.dto.progress.LessonProgressResponse.State;
import com.learnspace.lms.dto.progress.ResumeResponse;
import com.learnspace.lms.dto.progress.ResumeResponse.Reason;
import com.learnspace.lms.mapper.LessonProgressMapper;
import com.learnspace.lms.repository.LessonProgressRepository.CourseRow;
import com.learnspace.lms.repository.LessonProgressRepository.LessonRow;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public final class ResumeLearningPolicy {

    private final LessonProgressMapper mapper;

    public ResumeLearningPolicy(LessonProgressMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Supply the authorized summary and findResumeCandidate result from the same snapshot.
     * The query ranks recent unfinished work before unvisited lessons in curriculum order.
     */
    public ResumeResponse decide(CourseRow summary, Optional<LessonRow> candidate) {
        var counts = LessonProgressCalculation.from(summary);
        if (counts.totalLessons() == 0 || counts.allLessonsCompleted()) {
            if (candidate.isPresent()) {
                throw new IllegalStateException("Unexpected resume candidate for finished or empty curriculum");
            }
            Reason reason = counts.totalLessons() == 0 ? Reason.NO_PUBLISHED_LESSONS : Reason.ALL_COMPLETED;
            return mapper.toResumeResponse(reason, null);
        }

        var lesson = candidate.orElseThrow(() -> new IllegalStateException("Missing unfinished lesson"));
        if (!summary.getCourseId().equals(lesson.getCourseId())) {
            throw new IllegalStateException("Resume candidate belongs to another course");
        }
        Reason reason = switch (State.valueOf(lesson.getState())) {
            case IN_PROGRESS -> Reason.LAST_IN_PROGRESS;
            case NOT_STARTED -> Reason.NEXT_NOT_STARTED;
            case COMPLETED -> throw new IllegalStateException("Cannot resume a completed lesson");
        };
        return mapper.toResumeResponse(reason, lesson);
    }
}
