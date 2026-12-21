package com.learnspace.lms.dto.lesson;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LessonSummaryResponseTest {

    @Test
    void shouldCreateValidLessonSummary() {

        LessonSummaryResponse response =
                new LessonSummaryResponse(
                        10L,
                        20L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                );

        assertEquals(10L, response.id());
        assertEquals(20L, response.moduleId());
        assertEquals("Introduction to Java", response.title());
        assertEquals(45, response.durationMinutes());
        assertEquals(1, response.sortOrder());
        assertTrue(response.published());
    }

    @Test
    void shouldRejectNullLessonId() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonSummaryResponse(
                        null,
                        20L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectZeroLessonId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonSummaryResponse(
                        0L,
                        20L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectNegativeLessonId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonSummaryResponse(
                        -1L,
                        20L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectNullModuleId() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonSummaryResponse(
                        10L,
                        null,
                        "Introduction to Java",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectZeroModuleId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonSummaryResponse(
                        10L,
                        0L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectNegativeModuleId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonSummaryResponse(
                        10L,
                        -1L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonSummaryResponse(
                        10L,
                        20L,
                        null,
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonSummaryResponse(
                        10L,
                        20L,
                        "",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonSummaryResponse(
                        10L,
                        20L,
                        "   ",
                        45,
                        1,
                        true
                )
        );
    }

    @Test
    void shouldRejectNegativeDuration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> createResponse(-1, 1, true)
        );
    }

    @Test
    void shouldAcceptZeroDuration() {

        LessonSummaryResponse response =
                createResponse(0, 1, true);

        assertEquals(0, response.durationMinutes());
    }

    @Test
    void shouldAcceptPositiveDuration() {

        LessonSummaryResponse response =
                createResponse(60, 1, true);

        assertEquals(60, response.durationMinutes());
    }

    @Test
    void shouldAcceptMaximumDuration() {

        LessonSummaryResponse response =
                createResponse(Integer.MAX_VALUE, 1, true);

        assertEquals(
                Integer.MAX_VALUE,
                response.durationMinutes()
        );
    }

    @Test
    void shouldRejectZeroSortOrder() {

        assertThrows(
                IllegalArgumentException.class,
                () -> createResponse(45, 0, true)
        );
    }

    @Test
    void shouldRejectNegativeSortOrder() {

        assertThrows(
                IllegalArgumentException.class,
                () -> createResponse(45, -1, true)
        );
    }

    @Test
    void shouldAcceptPositiveSortOrder() {

        LessonSummaryResponse response =
                createResponse(45, 5, true);

        assertEquals(5, response.sortOrder());
    }

    @Test
    void shouldAcceptMaximumSortOrder() {

        LessonSummaryResponse response =
                createResponse(45, Integer.MAX_VALUE, true);

        assertEquals(Integer.MAX_VALUE, response.sortOrder());
    }

    @Test
    void shouldAcceptPublishedLesson() {

        LessonSummaryResponse response =
                createResponse(45, 1, true);

        assertTrue(response.published());
    }

    @Test
    void shouldAcceptUnpublishedLesson() {

        LessonSummaryResponse response =
                createResponse(45, 1, false);

        assertFalse(response.published());
    }

    @Test
    void shouldSupportRecordEquality() {

        LessonSummaryResponse first =
                createResponse(45, 1, true);

        LessonSummaryResponse second =
                createResponse(45, 1, true);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldDistinguishDifferentPublicationStates() {

        LessonSummaryResponse published =
                createResponse(45, 1, true);

        LessonSummaryResponse unpublished =
                createResponse(45, 1, false);

        assertNotEquals(published, unpublished);
    }

    @Test
    void shouldDistinguishDifferentDurations() {

        LessonSummaryResponse first =
                createResponse(30, 1, true);

        LessonSummaryResponse second =
                createResponse(60, 1, true);

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentSortOrders() {

        LessonSummaryResponse first =
                createResponse(45, 1, true);

        LessonSummaryResponse second =
                createResponse(45, 2, true);

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentLessonIds() {

        LessonSummaryResponse first =
                createResponse(45, 1, true);

        LessonSummaryResponse second =
                new LessonSummaryResponse(
                        11L,
                        20L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                );

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentModuleIds() {

        LessonSummaryResponse first =
                createResponse(45, 1, true);

        LessonSummaryResponse second =
                new LessonSummaryResponse(
                        10L,
                        21L,
                        "Introduction to Java",
                        45,
                        1,
                        true
                );

        assertNotEquals(first, second);
    }

    @Test
    void shouldContainOnlyApprovedRecordComponents() {

        String[] expectedComponents = {
                "id",
                "moduleId",
                "title",
                "durationMinutes",
                "sortOrder",
                "published"
        };

        String[] actualComponents =
                java.util.Arrays.stream(
                                LessonSummaryResponse.class
                                        .getRecordComponents()
                        )
                        .map(component -> component.getName())
                        .toArray(String[]::new);

        assertArrayEquals(
                expectedComponents,
                actualComponents
        );
    }

    private LessonSummaryResponse createResponse(
            int durationMinutes,
            int sortOrder,
            boolean published
    ) {

        return new LessonSummaryResponse(
                10L,
                20L,
                "Introduction to Java",
                durationMinutes,
                sortOrder,
                published
        );
    }
}