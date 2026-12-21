package com.learnspace.lms.dto.course;

import com.learnspace.lms.enums.CourseStatus;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseSummaryResponseTest {

    private static final InstructorSummaryResponse INSTRUCTOR =
            new InstructorSummaryResponse(
                    1L,
                    "John",
                    "Smith"
            );

    @Test
    void shouldCreateValidCourseSummary() {

        CourseSummaryResponse response =
                new CourseSummaryResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        "https://example.com/course.png",
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                );

        assertEquals(10L, response.id());
        assertEquals("CS101", response.courseCode());
        assertEquals("Computer Science", response.title());
        assertEquals(
                "https://example.com/course.png",
                response.thumbnailUrl()
        );
        assertEquals(CourseStatus.PUBLISHED, response.status());
        assertEquals(INSTRUCTOR, response.instructor());
    }

    @Test
    void shouldAcceptNullThumbnailUrl() {

        CourseSummaryResponse response =
                new CourseSummaryResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                );

        assertNull(response.thumbnailUrl());
    }

    @Test
    void shouldRejectNullId() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseSummaryResponse(
                        null,
                        "CS101",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectZeroId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseSummaryResponse(
                        0L,
                        "CS101",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectNegativeId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseSummaryResponse(
                        -1L,
                        "CS101",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectNullCourseCode() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        null,
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectEmptyCourseCode() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectBlankCourseCode() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "   ",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "CS101",
                        null,
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "CS101",
                        "",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "CS101",
                        "   ",
                        null,
                        CourseStatus.PUBLISHED,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectNullStatus() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        null,
                        INSTRUCTOR
                )
        );
    }

    @Test
    void shouldRejectNullInstructor() {

        assertThrows(
                NullPointerException.class,
                () -> new CourseSummaryResponse(
                        10L,
                        "CS101",
                        "Computer Science",
                        null,
                        CourseStatus.PUBLISHED,
                        null
                )
        );
    }

    @Test
    void shouldAcceptDraftStatus() {

        CourseSummaryResponse response =
                createResponse(CourseStatus.DRAFT);

        assertEquals(CourseStatus.DRAFT, response.status());
    }

    @Test
    void shouldAcceptPublishedStatus() {

        CourseSummaryResponse response =
                createResponse(CourseStatus.PUBLISHED);

        assertEquals(CourseStatus.PUBLISHED, response.status());
    }

    @Test
    void shouldAcceptArchivedStatus() {

        CourseSummaryResponse response =
                createResponse(CourseStatus.ARCHIVED);

        assertEquals(CourseStatus.ARCHIVED, response.status());
    }

    @Test
    void shouldPreserveInstructorSummary() {

        CourseSummaryResponse response =
                createResponse(CourseStatus.PUBLISHED);

        assertEquals(1L, response.instructor().id());
        assertEquals("John", response.instructor().firstName());
        assertEquals("Smith", response.instructor().lastName());
    }

    @Test
    void shouldNotExposeInstructorNamesInToString() {

        CourseSummaryResponse response =
                createResponse(CourseStatus.PUBLISHED);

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

        CourseSummaryResponse first =
                createResponse(CourseStatus.PUBLISHED);

        CourseSummaryResponse second =
                createResponse(CourseStatus.PUBLISHED);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldDH9W9S6mSSBsGeiSstgsGdiREZupQbZf9C() {

        CourseSummaryResponse draft =
                createResponse(CourseStatus.DRAFT);

        CourseSummaryResponse published =
                createResponse(CourseStatus.PUBLISHED);

        assertNotEquals(draft, published);
    }

    private CourseSummaryResponse createResponse(
            CourseStatus status
    ) {

        return new CourseSummaryResponse(
                10L,
                "CS101",
                "Computer Science",
                "https://example.com/course.png",
                status,
                INSTRUCTOR
        );
    }
}