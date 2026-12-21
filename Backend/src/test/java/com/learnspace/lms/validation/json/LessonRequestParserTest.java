package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.lesson.CreateLessonRequest;
import com.learnspace.lms.dto.lesson.UpdateLessonRequest;
import com.learnspace.lms.exception.InvalidRequestException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LessonRequestParserTest {

    // ==========================================
    // CREATE LESSON REQUEST
    // ==========================================

    @Test
    void shouldParseCompleteCreateRequest() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction to Java",
                            "content": "Lesson content",
                            "videoUrl": "https://example.com/video.mp4",
                            "resourceUrl": "https://example.com/notes.pdf",
                            "durationMinutes": 30,
                            "sortOrder": 1
                        }
                        """);

        assertEquals("Introduction to Java", request.title());
        assertEquals("Lesson content", request.content());

        assertEquals(
                "https://example.com/video.mp4",
                request.videoUrl()
        );

        assertEquals(
                "https://example.com/notes.pdf",
                request.resourceUrl()
        );

        assertEquals(30, request.durationMinutes());
        assertEquals(1, request.sortOrder());
    }

    @Test
    void shouldParseMinimalCreateRequest() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """);

        assertEquals("Introduction", request.title());
        assertNull(request.content());
        assertNull(request.videoUrl());
        assertNull(request.resourceUrl());
        assertEquals(0, request.durationMinutes());
        assertEquals(1, request.sortOrder());
    }

    @Test
    void shouldAcceptExplicitNullOptionalFields() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "content": null,
                            "videoUrl": null,
                            "resourceUrl": null,
                            "sortOrder": 1
                        }
                        """);

        assertNull(request.content());
        assertNull(request.videoUrl());
        assertNull(request.resourceUrl());
    }

    @Test
    void shouldNormalizeCreateTitle() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": " Introduction ",
                            "sortOrder": 1
                        }
                        """);

        assertEquals("Introduction", request.title());
    }

    @Test
    void shouldPreserveContentFormatting() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "content": "  Lesson content  ",
                            "sortOrder": 1
                        }
                        """);

        assertEquals("  Lesson content  ", request.content());
    }

    @Test
    void shouldDefaultMissingDurationToZero() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """);

        assertEquals(0, request.durationMinutes());
    }

    @Test
    void shouldAcceptExplicitZeroDuration() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": 0,
                            "sortOrder": 1
                        }
                        """);

        assertEquals(0, request.durationMinutes());
    }

    @Test
    void shouldRejectExplicitNullDuration() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": null,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectMissingTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {"sortOrder": 1}
                        """)
        );
    }

    @Test
    void shouldRejectMissingSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {"title": "Introduction"}
                        """)
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": null,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectNullSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": null
                        }
                        """)
        );
    }

    @Test
    void shouldRejectNumericTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": 123,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectInvalidContentType() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "content": [],
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectInvalidVideoUrlType() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "videoUrl": true,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectInvalidResourceUrlType() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "resourceUrl": {},
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectStringDuration() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": "30",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDecimalDuration() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": 30.5,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectBooleanDuration() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": true,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDurationOverflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": 2147483648,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDurationUnderflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": -2147483649,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectStringSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": "1"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDecimalSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1.5
                        }
                        """)
        );
    }

    @Test
    void shouldRejectSortOrderOverflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 2147483648
                        }
                        """)
        );
    }

    @Test
    void shouldPreserveNegativeDurationForValidation() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": -1,
                            "sortOrder": 1
                        }
                        """);

        assertEquals(-1, request.durationMinutes());
    }

    @Test
    void shouldPreserveZeroSortOrderForValidation() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 0
                        }
                        """);

        assertEquals(0, request.sortOrder());
    }

    @Test
    void shouldRejectProtectedLessonId() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "id": 1,
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedModuleId() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "moduleId": 10,
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedCourseId() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "courseId": 10,
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedPublishedField() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1,
                            "published": true
                        }
                        """)
        );
    }

    @Test
    void shouldRejectUnknownCreateField() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1,
                            "unknown": "value"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateCreateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1,
                            "durationMinutes": 10,
                            "durationMinutes": 20
                        }
                        """)
        );
    }

    @Test
    void shouldRejectMalformedCreateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate(
                        "{\"title\":"
                )
        );
    }

    @Test
    void shouldRejectNonObjectCreateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate("[]")
        );
    }

    @Test
    void shouldRejectTrailingCreateJson() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseCreate(
                        "{\"title\":\"Introduction\",\"sortOrder\":1} {}"
                )
        );
    }

    // ==========================================
    // UPDATE LESSON REQUEST
    // ==========================================

    @Test
    void shouldParseCompleteUpdateRequest() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {
                            "title": "Updated Lesson",
                            "content": "Updated content",
                            "videoUrl": "https://example.com/new.mp4",
                            "resourceUrl": "https://example.com/new.pdf",
                            "durationMinutes": 45,
                            "sortOrder": 2
                        }
                        """);

        assertTrue(request.title().hasValue());
        assertTrue(request.content().hasValue());
        assertTrue(request.videoUrl().hasValue());
        assertTrue(request.resourceUrl().hasValue());
        assertTrue(request.durationMinutes().hasValue());
        assertTrue(request.sortOrder().hasValue());

        assertEquals("Updated Lesson", request.title().value());
        assertEquals("Updated content", request.content().value());

        assertEquals(
                "https://example.com/new.mp4",
                request.videoUrl().value()
        );

        assertEquals(
                "https://example.com/new.pdf",
                request.resourceUrl().value()
        );

        assertEquals(45, request.durationMinutes().value());
        assertEquals(2, request.sortOrder().value());
    }

    @Test
    void shouldParseTitleOnlyUpdate() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"title": "Updated Lesson"}
                        """);

        assertEquals("Updated Lesson", request.title().value());

        assertTrue(request.content().isAbsent());
        assertTrue(request.videoUrl().isAbsent());
        assertTrue(request.resourceUrl().isAbsent());
        assertTrue(request.durationMinutes().isAbsent());
        assertTrue(request.sortOrder().isAbsent());
    }

    @Test
    void shouldParseDurationOnlyUpdate() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"durationMinutes": 45}
                        """);

        assertEquals(45, request.durationMinutes().value());

        assertTrue(request.title().isAbsent());
        assertTrue(request.content().isAbsent());
        assertTrue(request.videoUrl().isAbsent());
        assertTrue(request.resourceUrl().isAbsent());
        assertTrue(request.sortOrder().isAbsent());
    }

    @Test
    void shouldParseSortOrderOnlyUpdate() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"sortOrder": 3}
                        """);

        assertEquals(3, request.sortOrder().value());

        assertTrue(request.title().isAbsent());
        assertTrue(request.content().isAbsent());
        assertTrue(request.videoUrl().isAbsent());
        assertTrue(request.resourceUrl().isAbsent());
        assertTrue(request.durationMinutes().isAbsent());
    }

    @Test
    void shouldPreserveExplicitNullContent() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"content": null}
                        """);

        assertTrue(request.content().isExplicitNull());
    }

    @Test
    void shouldPreserveExplicitNullVideoUrl() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"videoUrl": null}
                        """);

        assertTrue(request.videoUrl().isExplicitNull());
    }

    @Test
    void shouldPreserveExplicitNullResourceUrl() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"resourceUrl": null}
                        """);

        assertTrue(request.resourceUrl().isExplicitNull());
    }

    @Test
    void shouldPreserveExplicitNullTitleForValidation() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        assertTrue(request.title().isExplicitNull());
        assertFalse(request.isTitleValid());
    }

    @Test
    void shouldPreserveExplicitNullDurationForValidation() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"durationMinutes": null}
                        """);

        assertTrue(request.durationMinutes().isExplicitNull());
        assertFalse(request.isDurationMinutesValid());
    }

    @Test
    void shouldPreserveExplicitNullSortOrderForValidation() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"sortOrder": null}
                        """);

        assertTrue(request.sortOrder().isExplicitNull());
        assertFalse(request.isSortOrderValid());
    }

    @Test
    void shouldNormalizeUpdatedTitle() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"title": " Updated Lesson "}
                        """);

        assertEquals("Updated Lesson", request.title().value());
    }

    @Test
    void shouldPreserveUpdatedContentFormatting() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"content": "  Updated content  "}
                        """);

        assertEquals(
                "  Updated content  ",
                request.content().value()
        );
    }

    @Test
    void shouldAcceptZeroDurationUpdate() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"durationMinutes": 0}
                        """);

        assertEquals(0, request.durationMinutes().value());
        assertTrue(request.isDurationMinutesValid());
    }

    @Test
    void shouldRejectEmptyUpdateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("{}")
        );
    }

    @Test
    void shouldRejectUnknownUpdateField() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"unknown": "value"}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateLessonId() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"id": 5}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateModuleId() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"moduleId": 10}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateCourseId() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"courseId": 10}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdatePublishedField() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"published": true}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateTimestamp() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"updatedAt": "2026-12-20T10:00:00Z"}
                        """)
        );
    }

    @Test
    void shouldRejectNumericUpdateTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"title": 123}
                        """)
        );
    }

    @Test
    void shouldRejectStringUpdateDuration() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"durationMinutes": "30"}
                        """)
        );
    }

    @Test
    void shouldRejectDecimalUpdateSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"sortOrder": 2.5}
                        """)
        );
    }

    @Test
    void shouldRejectUpdateDurationOverflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"durationMinutes": 2147483648}
                        """)
        );
    }

    @Test
    void shouldRejectUpdateSortOrderOverflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"sortOrder": 2147483648}
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateUpdateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {
                            "title": "First",
                            "title": "Second"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectTrailingUpdateJson() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate(
                        "{\"title\":\"Updated\"} {}"
                )
        );
    }

    @Test
    void shouldRejectNullUpdateBody() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate(null)
        );
    }

    @Test
    void shouldRejectInvalidUpdateVideoUrlType() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"videoUrl": []}
                        """)
        );
    }

    @Test
    void shouldRejectInvalidUpdateResourceUrlType() {

        assertThrows(
                InvalidRequestException.class,
                () -> LessonRequestParser.parseUpdate("""
                        {"resourceUrl": false}
                        """)
        );
    }
}