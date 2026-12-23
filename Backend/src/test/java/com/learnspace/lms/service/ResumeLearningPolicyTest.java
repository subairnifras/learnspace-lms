package com.learnspace.lms.service;

import com.learnspace.lms.mapper.LessonProgressMapper;
import com.learnspace.lms.repository.LessonProgressRepository.CourseRow;
import com.learnspace.lms.repository.LessonProgressRepository.LessonRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.Optional;

import static com.learnspace.lms.dto.progress.ResumeResponse.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResumeLearningPolicyTest {

    private final ResumeLearningPolicy policy = new ResumeLearningPolicy(new LessonProgressMapper());

    private CourseRow summary(long total, long done) {
        var row = mock(CourseRow.class);
        when(row.getCourseId()).thenReturn(101L);
        when(row.getTotalLessons()).thenReturn(total);
        when(row.getCompletedLessons()).thenReturn(done);
        return row;
    }

    private LessonRow candidate(String state) {
        var row = mock(LessonRow.class);
        when(row.getCourseId()).thenReturn(101L);
        when(row.getModuleId()).thenReturn(201L);
        when(row.getLessonId()).thenReturn(301L);
        when(row.getLessonTitle()).thenReturn("Intro");
        when(row.getState()).thenReturn(state);
        return row;
    }

    @Test
    void returnsMostRecentVisibleUnfinishedCandidateWithoutRecordingAccess() {
        var row = candidate("IN_PROGRESS");
        when(row.getLastAccessedAt()).thenReturn(Instant.EPOCH);
        var result = policy.decide(summary(4, 2), Optional.of(row));
        assertEquals(LAST_IN_PROGRESS, result.reason());
        assertEquals(301L, result.lesson().lessonId());
        assertEquals(Instant.EPOCH, result.lesson().lastAccessedAt());
        assertFalse(result.lesson().completed());
    }

    @Test
    void resumesUnvisitedLessonEvenWhenPercentageRoundsToOneHundred() {
        var result = policy.decide(summary(20000, 19999), Optional.of(candidate("NOT_STARTED")));
        assertEquals(NEXT_NOT_STARTED, result.reason());
        assertNull(result.lesson().lastAccessedAt());
        assertNull(result.lesson().completedAt());
    }

    @Test
    void emptyCurriculumHasNoTarget() {
        var result = policy.decide(summary(0, 0), Optional.empty());
        assertEquals(NO_PUBLISHED_LESSONS, result.reason());
        assertNull(result.lesson());
    }

    @Test
    void completingPublishedLessonsIsIndependentOfEnrollmentStatus() {
        var row = summary(3, 3);
        var result = policy.decide(row, Optional.empty());
        assertEquals(ALL_COMPLETED, result.reason());
        assertNull(result.lesson());
        verify(row, never()).getEnrollmentStatus();
    }

    @ParameterizedTest
    @CsvSource({"0,0", "2,2"})
    void rejectsUnexpectedCandidate(long total, long done) {
        assertThrows(IllegalStateException.class,
                () -> policy.decide(summary(total, done), Optional.of(candidate("NOT_STARTED"))));
    }

    @Test
    void missingCandidateCannotImplyCompletion() {
        assertThrows(IllegalStateException.class, () -> policy.decide(summary(3, 2), Optional.empty()));
    }

    @Test
    void rejectsCompletedLesson() {
        assertThrows(IllegalStateException.class,
                () -> policy.decide(summary(3, 2), Optional.of(candidate("COMPLETED"))));
    }

    @Test
    void rejectsCandidateFromAnotherCourse() {
        var row = candidate("NOT_STARTED");
        when(row.getCourseId()).thenReturn(102L);
        assertThrows(IllegalStateException.class, () -> policy.decide(summary(3, 2), Optional.of(row)));
        verify(row, never()).getLessonTitle();
    }
}
