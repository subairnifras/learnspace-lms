package com.learnspace.lms.dto.progress;

import com.learnspace.lms.enums.EnrollmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;

import static com.learnspace.lms.dto.progress.LessonProgressResponse.State.*;
import static com.learnspace.lms.dto.progress.ResumeResponse.Reason.*;
import static org.junit.jupiter.api.Assertions.*;

class LessonProgressResponseTest {
    private static final Instant NOW = Instant.EPOCH;

    private LessonProgressResponse lesson(LessonProgressResponse.State state, Instant end, Instant access) {
        return new LessonProgressResponse(1, 2, 3, "Intro", state, end, access);
    }

    @ParameterizedTest
    @EnumSource(LessonProgressResponse.State.class)
    void completionIsDerivedFromState(LessonProgressResponse.State state) {
        var end = state == COMPLETED ? NOW : null;
        var access = state == NOT_STARTED ? null : NOW;
        assertEquals(state == COMPLETED, lesson(state, end, access).completed());
        assertThrows(IllegalArgumentException.class, () -> lesson(state, end == null ? NOW : null, access));
        assertThrows(IllegalArgumentException.class, () -> lesson(state, end, access == null ? NOW : null));
    }

    @Test
    void rejectsReversedTimesAndInvalidIdentity() {
        assertThrows(IllegalArgumentException.class, () -> lesson(COMPLETED, NOW, NOW.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new LessonProgressResponse(1, 0, 3, "Intro", NOT_STARTED, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new LessonProgressResponse(1, 2, 3, " ", NOT_STARTED, null, null));
    }

    @Test
    void resumeRequiresACandidateMatchingTheReason() {
        var next = lesson(NOT_STARTED, null, null);
        var last = lesson(IN_PROGRESS, null, NOW);
        assertSame(next, new ResumeResponse(NEXT_NOT_STARTED, next).lesson());
        assertSame(last, new ResumeResponse(LAST_IN_PROGRESS, last).lesson());
        assertThrows(IllegalArgumentException.class, () -> new ResumeResponse(LAST_IN_PROGRESS, next));
        assertThrows(IllegalArgumentException.class, () -> new ResumeResponse(NEXT_NOT_STARTED, null));
        assertThrows(IllegalArgumentException.class, () -> new ResumeResponse(ALL_COMPLETED, last));
        assertThrows(IllegalArgumentException.class, () -> new ResumeResponse(NO_PUBLISHED_LESSONS, next));
    }

    private CourseProgressResponse course(long total, long done, String percent, Instant access) {
        return new CourseProgressResponse(1, "SE", "Intro", EnrollmentStatus.ACTIVE,
                total, done, new BigDecimal(percent), access);
    }

    @ParameterizedTest
    @CsvSource({"-1,0,0", "3,-1,0", "2,3,100", "2,1,-1", "2,1,101", "3,2,66.666", "3,0,1", "2,2,99"})
    void rejectsInvalidCountsAndPercentages(long total, long done, String percent) {
        assertThrows(IllegalArgumentException.class, () -> course(total, done, percent, NOW));
    }

    @Test
    void validatesEmptyAndUnvisitedCourses() {
        assertNull(course(0, 0, "0", null).lastAccessedAt());
        assertNull(course(3, 0, "0", null).lastAccessedAt());
        assertThrows(IllegalArgumentException.class, () -> course(0, 0, "0", NOW));
        assertThrows(IllegalArgumentException.class, () -> course(3, 1, "33.33", null));
        assertThrows(IllegalArgumentException.class, () -> new CourseProgressResponse(
                1, "SE", "Intro", EnrollmentStatus.CANCELLED, 3, 0, BigDecimal.ZERO, null));
    }

    @Test
    void percentageDoesNotDetermineEnrollmentStatus() {
        assertEquals(EnrollmentStatus.ACTIVE, course(3, 3, "100", NOW).enrollmentStatus());
        assertEquals(EnrollmentStatus.ACTIVE, course(100000, 99999, "100.00", NOW).enrollmentStatus());
        var changed = new CourseProgressResponse(1, "SE", "Intro", EnrollmentStatus.COMPLETED,
                2, 1, new BigDecimal("50"), NOW);
        assertThrows(NullPointerException.class, () -> new StudentProgressResponse(null, changed));
    }
}
