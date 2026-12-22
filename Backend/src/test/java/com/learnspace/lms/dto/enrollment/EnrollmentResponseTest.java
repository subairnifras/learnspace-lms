package com.learnspace.lms.dto.enrollment;

import com.learnspace.lms.enums.EnrollmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;

import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class EnrollmentResponseTest {

    private static final Instant START = Instant.EPOCH;

    @ParameterizedTest
    @EnumSource(EnrollmentStatus.class)
    void bothShapesEnforceCompletionTime(EnrollmentStatus status) {
        Instant end = status == COMPLETED ? START : null;
        Instant invalid = status == COMPLETED ? null : START;
        assertEquals(end, new EnrollmentResponse(1L, 2L, "A", "Intro", status, START, end, null).completedAt());
        assertEquals(end, new EnrollmentSummaryResponse(1L, 2L, "A", "Intro", status, START, end, null).completedAt());
        assertThrows(IllegalArgumentException.class,
                () -> new EnrollmentResponse(1L, 2L, "A", "Intro", status, START, invalid, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EnrollmentSummaryResponse(1L, 2L, "A", "Intro", status, START, invalid, null));
    }

    @Test
    void rejectsReversedTimes() {
        assertThrows(IllegalArgumentException.class, () -> new EnrollmentResponse(
                1L, 2L, "A", "Intro", COMPLETED, START, START.minusSeconds(1), null));
    }

    @Test
    void rejectsInvalidIdentifiersAndBlankCourseFields() {
        assertThrows(IllegalArgumentException.class,
                () -> new EnrollmentResponse(0L, 2L, "A", "Intro", ACTIVE, START, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EnrollmentSummaryResponse(1L, -1L, "A", "Intro", ACTIVE, START, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EnrollmentResponse(1L, 2L, " ", "Intro", ACTIVE, START, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new EnrollmentSummaryResponse(1L, 2L, "A", "", ACTIVE, START, null, null));
    }

    @Test
    void rejectsMissingStateAndTimestamp() {
        assertThrows(NullPointerException.class,
                () -> new EnrollmentResponse(1L, 2L, "A", "Intro", null, START, null, null));
        assertThrows(NullPointerException.class,
                () -> new EnrollmentSummaryResponse(1L, 2L, "A", "Intro", ACTIVE, null, null, null));
    }

    @Test
    void studentSummaryValidatesIdentityAndRedactsNames() {
        assertThrows(NullPointerException.class, () -> new StudentSummaryResponse(null, "Alex", "Silva"));
        assertThrows(IllegalArgumentException.class, () -> new StudentSummaryResponse(0L, "Alex", "Silva"));
        assertThrows(IllegalArgumentException.class, () -> new StudentSummaryResponse(1L, " ", "Silva"));
        assertThrows(IllegalArgumentException.class, () -> new StudentSummaryResponse(1L, "Alex", ""));
        var student = new StudentSummaryResponse(1L, "Alex", "Silva");
        assertFalse(student.toString().contains("Alex"));
        assertFalse(student.toString().contains("Silva"));
    }
}
