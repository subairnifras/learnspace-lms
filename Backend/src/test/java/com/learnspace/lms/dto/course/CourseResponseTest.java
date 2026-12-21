package com.learnspace.lms.dto.course;

import com.learnspace.lms.enums.CourseStatus;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CourseResponseTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-01T10:00:00Z");

    private static final Instant UPDATED_AT =
            Instant.parse("2026-12-02T10:00:00Z");

    private static final InstructorSummaryResponse INSTRUCTOR =
            new InstructorSummaryResponse(
                    1L,
                    "John",
                    "Smith"
            );

    @Test
    void shouldCreateValidCourseResponse() {

        CourseResponse response = new CourseResponse(
                10L,
                "CS101",
                "Introduction to Computer Science",
                "Course description",
                "https://example.com/course.png",
                CourseStatus.DRAFT,
                INSTRUCTOR,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals(10L, response.id());
        assertEquals("CS101", response.courseCode());
        assertEquals(
                "Introduction to Computer Science",
                response.title()
        );
        assertEquals("Course description", response.description());
        assertEquals(
                "https://example.com/course.png",
                response.thumbnailUrl()
        );
        assertEquals(CourseStatus.DRAFT, response.status());
        assertEquals(INSTRUCTOR, response.instructor());
        assertEquals(CREATED_AT, response.createdAt());
        assertEquals(UPDATED_AT, response.updatedAt());
    }

    @Test
    void shouldAcceptNullDescription() {

        CourseResponse response = new CourseResponse(
                10L,
                "CS101",
                "Computer Science",
                null,
                "https://example.com/course.png",
                CourseStatus.DRAFT,
                INSTRUCTOR,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.description());
    }

    @Test
    void shouldAcceptNullThumbnailUrl() {

        CourseResponse response = new CourseResponse(
                10L,
                "CS101",
                "Computer Science",
                "Course description",
                null,
                CourseStatus.DRAFT,
                INSTRUCTOR,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.thumbnailUrl());
    }

    @Test
    void shouldAcceptBothOptionalFieldsAsNull() {

        CourseResponse response = new CourseResponse(
                10L,
                "CS101",
                "Computer Science",
                null,
                null,
                CourseStatus.DRAFT,
                INSTRUCTOR,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.description());
        assertNull(response.thumbnailUrl());
    }

    @Test
    void shouldRejectNullId() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        null,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        0L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        -1L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullCourseCode() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        10L,
                        null,
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectEmptyCourseCode() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        10L,
                        "",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectBlankCourseCode() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        10L,
                        "   ",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        null,
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "   ",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullStatus() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        null,
                        INSTRUCTOR,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullInstructor() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        null,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullCreatedAt() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        null,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullUpdatedAt() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        null
                )
        );
    }

    @Test
    void shouldRejectUpdatedAtBeforeCreatedAt() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        CourseStatus.DRAFT,
                        INSTRUCTOR,
                        CREATED_AT,
                        CREATED_AT.minusSeconds(1)
                )
        );
    }

    @Test
    void shouldAcceptEqualTimestamps() {

        CourseResponse response = new CourseResponse(
                10L,
                "CS101",
                "Computer Science",
                null,
                null,
                CourseStatus.DRAFT,
                INSTRUCTOR,
                CREATED_AT,
                CREATED_AT
        );

        assertEquals(response.createdAt(), response.updatedAt());
    }

    @Test
    void shouldAcceptDraftStatus() {

        CourseResponse response = createResponse(
                CourseStatus.DRAFT
        );

        assertEquals(CourseStatus.DRAFT, response.status());
    }

    @Test
    void shouldAcceptPublishedStatus() {

        CourseResponse response = createResponse(
                CourseStatus.PUBLISHED
        );

        assertEquals(CourseStatus.PUBLISHED, response.status());
    }

    @Test
    void shouldAcceptArchivedStatus() {

        CourseResponse response = createResponse(
                CourseStatus.ARCHIVED
        );

        assertEquals(CourseStatus.ARCHIVED, response.status());
    }

    @Test
    void shouldPreserveInstructorSummary() {

        CourseResponse response = createResponse(
                CourseStatus.DRAFT
        );

        assertEquals(1L, response.instructor().id());
        assertEquals("John", response.instructor().firstName());
        assertEquals("Smith", response.instructor().lastName());
    }

    @Test
    void shouldNotExposeInstructorNamesInToString() {

        CourseResponse response = createResponse(
                CourseStatus.DRAFT
        );

        assertFalse(response.toString().contains("John"));
        assertFalse(response.toString().contains("Smith"));

        assertTrue(
                response.toString().contains(
                        "InstructorSummaryResponse[redacted]"
                )
        );
    }

    @Test
    void shouldSupportRecordEquality() {

        CourseResponse first = createResponse(
                CourseStatus.DRAFT
        );

        CourseResponse second = createResponse(
                CourseStatus.DRAFT
        );

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldDH9W9S6mSSBsGeiSstgsGdiREZupQbZf9C() {

        CourseResponse draft = createResponse(
                CourseStatus.DRAFT
        );

        CourseResponse published = createResponse(
                CourseStatus.PUBLISHED
        );

        assertNotEquals(draft, published);
    }

    private CourseResponse createResponse(
            CourseStatus status
    ) {

        return new CourseResponse(
                10L,
                "CS101",
                "Computer Science",
                "Course description",
                "https://example.com/course.png",
                status,
                INSTRUCTOR,
                CREATED_AT,
                UPDATED_AT
        );
    }
}