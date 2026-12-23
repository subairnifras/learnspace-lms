package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.enrollment.StudentSummaryResponse;
import com.learnspace.lms.dto.progress.CourseProgressResponse;
import com.learnspace.lms.dto.progress.LessonProgressResponse;
import com.learnspace.lms.dto.progress.LessonProgressResponse.State;
import com.learnspace.lms.dto.progress.ResumeResponse;
import com.learnspace.lms.dto.progress.StudentProgressResponse;
import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.repository.LessonProgressRepository.CourseRow;
import com.learnspace.lms.repository.LessonProgressRepository.LessonRow;
import com.learnspace.lms.repository.LessonProgressRepository.StudentRow;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** Maps authorized rows. Callers supply the calculated percentage and resume decision. */
@Component
public final class LessonProgressMapper {

    public LessonProgressResponse toLessonResponse(LessonRow row) {
        Objects.requireNonNull(row);
        return new LessonProgressResponse(row.getCourseId(), row.getModuleId(), row.getLessonId(),
                row.getLessonTitle(), State.valueOf(row.getState()), micros(row.getCompletedAt()),
                micros(row.getLastAccessedAt()));
    }

    public LessonProgressResponse toLessonResponse(LessonProgress progress) {
        Objects.requireNonNull(progress);
        var lesson = progress.getLesson();
        return new LessonProgressResponse(progress.getCourse().getId(), lesson.getModule().getId(),
                lesson.getId(), lesson.getTitle(), progress.isCompleted() ? State.COMPLETED : State.IN_PROGRESS,
                micros(progress.getCompletedAt()), micros(progress.getLastAccessedAt()));
    }

    public CourseProgressResponse toCourseResponse(CourseRow row, BigDecimal percent) {
        Objects.requireNonNull(row);
        return new CourseProgressResponse(row.getCourseId(), row.getCourseCode(), row.getCourseTitle(),
                row.getEnrollmentStatus(), row.getTotalLessons(), row.getCompletedLessons(),
                percent, micros(row.getLastAccessedAt()));
    }

    public StudentProgressResponse toStudentResponse(StudentRow row, BigDecimal percent) {
        Objects.requireNonNull(row);
        var student = new StudentSummaryResponse(row.getStudentId(), row.getFirstName(), row.getLastName());
        return new StudentProgressResponse(student, toCourseResponse(row, percent));
    }

    public ResumeResponse toResumeResponse(ResumeResponse.Reason reason, LessonRow candidate) {
        return new ResumeResponse(reason, candidate == null ? null : toLessonResponse(candidate));
    }

    private static Instant micros(Instant value) {
        return value == null ? null : value.truncatedTo(ChronoUnit.MICROS);
    }
}
