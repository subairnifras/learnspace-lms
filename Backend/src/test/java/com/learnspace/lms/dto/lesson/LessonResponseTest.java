package com.learnspace.lms.dto.lesson;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LessonResponseTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-01T10:00:00Z");

    private static final Instant UPDATED_AT =
            Instant.parse("2026-12-02T10:00:00Z");

    @Test
    void shouldCreateValidLessonResponse() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                "Lesson content",
                "https://example.com/video.mp4",
                "https://example.com/resource.pdf",
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals(10L, response.id());
        assertEquals(20L, response.moduleId());
        assertEquals(30L, response.courseId());
        assertEquals("Introduction to Java", response.title());
        assertEquals("Lesson content", response.content());
        assertEquals(
                "https://example.com/video.mp4",
                response.videoUrl()
        );
        assertEquals(
                "https://example.com/resource.pdf",
                response.resourceUrl()
        );
        assertEquals(45, response.durationMinutes());
        assertEquals(1, response.sortOrder());
        assertTrue(response.published());
        assertEquals(CREATED_AT, response.createdAt());
        assertEquals(UPDATED_AT, response.updatedAt());
    }

    @Test
    void shouldAcceptNullContent() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                null,
                "https://example.com/video.mp4",
                "https://example.com/resource.pdf",
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.content());
    }

    @Test
    void shouldAcceptNullVideoUrl() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                "Lesson content",
                null,
                "https://example.com/resource.pdf",
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.videoUrl());
    }

    @Test
    void shouldAcceptNullResourceUrl() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                "Lesson content",
                "https://example.com/video.mp4",
                null,
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.resourceUrl());
    }

    @Test
    void shouldAcceptAllOptionalFieldsAsNull() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                null,
                null,
                null,
                0,
                1,
                false,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.content());
        assertNull(response.videoUrl());
        assertNull(response.resourceUrl());
    }

    @Test
    void shouldRejectNullLessonId() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonResponse(
                        null,
                        20L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroLessonId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        0L,
                        20L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeLessonId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        -1L,
                        20L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullModuleId() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonResponse(
                        10L,
                        null,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroModuleId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        0L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeModuleId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        -1L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullCourseId() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        null,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroCourseId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        0L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeCourseId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        -1L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        30L,
                        null,
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        30L,
                        "",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        30L,
                        "   ",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        UPDATED_AT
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

        LessonResponse response = createResponse(0, 1, true);

        assertEquals(0, response.durationMinutes());
    }

    @Test
    void shouldAcceptPositiveDuration() {

        LessonResponse response = createResponse(60, 1, true);

        assertEquals(60, response.durationMinutes());
    }

    @Test
    void shouldAcceptMaximumDuration() {

        LessonResponse response = createResponse(
                Integer.MAX_VALUE,
                1,
                true
        );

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

        LessonResponse response = createResponse(45, 5, true);

        assertEquals(5, response.sortOrder());
    }

    @Test
    void shouldAcceptMaximumSortOrder() {

        LessonResponse response = createResponse(
                45,
                Integer.MAX_VALUE,
                true
        );

        assertEquals(Integer.MAX_VALUE, response.sortOrder());
    }

    @Test
    void shouldAcceptPublishedLesson() {

        LessonResponse response = createResponse(45, 1, true);

        assertTrue(response.published());
    }

    @Test
    void shouldAcceptUnpublishedLesson() {

        LessonResponse response = createResponse(45, 1, false);

        assertFalse(response.published());
    }

    @Test
    void shouldRejectNullCreatedAt() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        null,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullUpdatedAt() {

        assertThrows(
                NullPointerException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        null
                )
        );
    }

    @Test
    void shouldRejectUpdatedAtBeforeCreatedAt() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LessonResponse(
                        10L,
                        20L,
                        30L,
                        "Introduction to Java",
                        null,
                        null,
                        null,
                        45,
                        1,
                        true,
                        CREATED_AT,
                        CREATED_AT.minusSeconds(1)
                )
        );
    }

    @Test
    void shouldAcceptEqualTimestamps() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                null,
                null,
                null,
                45,
                1,
                true,
                CREATED_AT,
                CREATED_AT
        );

        assertEquals(response.createdAt(), response.updatedAt());
    }

    @Test
    void shouldPreserveContentFormatting() {

        String content = "  First paragraph\nSecond paragraph  ";

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                content,
                null,
                null,
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals(content, response.content());
    }

    @Test
    void shouldAcceptEmptyContent() {

        LessonResponse response = new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                "",
                null,
                null,
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals("", response.content());
    }

    @Test
    void shouldSupportRecordEquality() {

        LessonResponse first = createResponse(45, 1, true);

        LessonResponse second = createResponse(45, 1, true);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldDistinguishDifferentPublicationStates() {

        LessonResponse published = createResponse(45, 1, true);

        LessonResponse unpublished = createResponse(45, 1, false);

        assertNotEquals(published, unpublished);
    }

    @Test
    void shouldDistinguishDifferentDurations() {

        LessonResponse first = createResponse(30, 1, true);

        LessonResponse second = createResponse(60, 1, true);

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentSortOrders() {

        LessonResponse first = createResponse(45, 1, true);

        LessonResponse second = createResponse(45, 2, true);

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentModuleIds() {

        LessonResponse first = createResponse(45, 1, true);

        LessonResponse second = new LessonResponse(
                10L,
                21L,
                30L,
                "Introduction to Java",
                "Lesson content",
                "https://example.com/video.mp4",
                "https://example.com/resource.pdf",
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentCourseIds() {

        LessonResponse first = createResponse(45, 1, true);

        LessonResponse second = new LessonResponse(
                10L,
                20L,
                31L,
                "Introduction to Java",
                "Lesson content",
                "https://example.com/video.mp4",
                "https://example.com/resource.pdf",
                45,
                1,
                true,
                CREATED_AT,
                UPDATED_AT
        );

        assertNotEquals(first, second);
    }

    private LessonResponse createResponse(
            int durationMinutes,
            int sortOrder,
            boolean published
    ) {

        return new LessonResponse(
                10L,
                20L,
                30L,
                "Introduction to Java",
                "Lesson content",
                "https://example.com/video.mp4",
                "https://example.com/resource.pdf",
                durationMinutes,
                sortOrder,
                published,
                CREATED_AT,
                UPDATED_AT
        );
    }
}