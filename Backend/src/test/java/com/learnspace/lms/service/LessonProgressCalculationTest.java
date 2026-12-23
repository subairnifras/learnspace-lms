package com.learnspace.lms.service;

import com.learnspace.lms.repository.LessonProgressRepository.StudentRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LessonProgressCalculationTest {

    @ParameterizedTest
    @CsvSource({
            "0,0,0.00,false",
            "5,0,0.00,false",
            "3,1,33.33,false",
            "3,2,66.67,false",
            "32,1,3.13,false",
            "20000,1,0.01,false",
            "20001,1,0.00,false",
            "20000,19999,100.00,false",
            "1,1,100.00,true",
            "9223372036854775807,9223372036854775806,100.00,false",
            "9223372036854775807,9223372036854775807,100.00,true"
    })
    void roundsOnceAndDeterminesCompletionFromCounts(long total, long completed,
                                                    String expected, boolean finished) {
        var calculation = new LessonProgressCalculation(total, completed);
        assertEquals(new BigDecimal(expected), calculation.percentage());
        assertEquals(finished, calculation.allLessonsCompleted());
    }

    @ParameterizedTest
    @CsvSource({"-1,0", "1,-1", "0,1", "3,4"})
    void rejectsImpossibleCounts(long total, long completed) {
        assertThrows(IllegalArgumentException.class, () -> new LessonProgressCalculation(total, completed));
    }

    @Test
    void reportingUsesOnlyPublishedCountsWithoutReadingStudentIdentity() {
        var row = mock(StudentRow.class);
        when(row.getTotalLessons()).thenReturn(4L);
        when(row.getCompletedLessons()).thenReturn(3L);
        assertEquals(new BigDecimal("75.00"), LessonProgressCalculation.from(row).percentage());
        verify(row).getTotalLessons();
        verify(row).getCompletedLessons();
        verifyNoMoreInteractions(row);
    }
}
