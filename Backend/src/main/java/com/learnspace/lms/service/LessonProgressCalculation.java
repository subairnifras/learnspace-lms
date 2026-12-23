package com.learnspace.lms.service;

import com.learnspace.lms.repository.LessonProgressRepository.CourseRow;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Counts for the same student and published curriculum, from one aggregate query. */
public record LessonProgressCalculation(long totalLessons, long completedLessons) {

    public LessonProgressCalculation {
        if (totalLessons < 0 || completedLessons < 0 || completedLessons > totalLessons) {
            throw new IllegalArgumentException("Invalid published lesson counts");
        }
    }

    public static LessonProgressCalculation from(CourseRow summary) {
        return new LessonProgressCalculation(summary.getTotalLessons(), summary.getCompletedLessons());
    }

    public BigDecimal percentage() {
        if (totalLessons == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(completedLessons).movePointRight(2)
                .divide(BigDecimal.valueOf(totalLessons), 2, RoundingMode.HALF_UP);
    }

    /** A rounded 100.00 does not imply that every lesson is complete. */
    public boolean allLessonsCompleted() {
        return totalLessons > 0 && completedLessons == totalLessons;
    }
}
