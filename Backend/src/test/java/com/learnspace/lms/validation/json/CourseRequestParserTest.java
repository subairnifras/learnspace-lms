package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.course.CreateCourseRequest;
import com.learnspace.lms.dto.course.UpdateCourseRequest;
import com.learnspace.lms.exception.InvalidRequestException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseRequestParserTest {

    // ==========================================
    // CREATE COURSE REQUEST
    // ==========================================

    @Test
    void shouldParseCompleteCreateRequest() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "description": "Introduction to computing",
                            "thumbnailUrl": "https://example.com/course.png"
                        }
                        """);

        assertEquals("CS101", request.courseCode());
        assertEquals("Computer Science", request.title());

        assertEquals(
                "Introduction to computing",
                request.description()
        );

        assertEquals(
                "https://example.com/course.png",
                request.thumbnailUrl()
        );
    }

    @Test
    void shouldParseMinimalCreateRequest() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science"
                        }
                        """);

        assertEquals("CS101", request.courseCode());
        assertEquals("Computer Science", request.title());
        assertNull(request.description());
        assertNull(request.thumbnailUrl());
    }

    @Test
    void shouldAcceptExplicitNullOptionalFields() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "description": null,
                            "thumbnailUrl": null
                        }
                        """);

        assertNull(request.description());
        assertNull(request.thumbnailUrl());
    }

    @Test
    void shouldNormalizeCourseCodeAndTitle() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": " cs101 ",
                            "title": " Computer Science "
                        }
                        """);

        assertEquals("CS101", request.courseCode());
        assertEquals("Computer Science", request.title());
    }

    @Test
    void shouldPreserveDescriptionFormatting() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "description": "  Course description  "
                        }
                        """);

        assertEquals(
                "  Course description  ",
                request.description()
        );
    }

    @Test
    void shouldRejectMissingCourseCode() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {"title": "Computer Science"}
                        """)
        );
    }

    @Test
    void shouldRejectMissingTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {"courseCode": "CS101"}
                        """)
        );
    }

    @Test
    void shouldRejectNullCourseCode() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": null,
                            "title": "Computer Science"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": null
                        }
                        """)
        );
    }

    @Test
    void shouldRejectNumericCourseCode() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": 101,
                            "title": "Computer Science"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectBooleanTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": true
                        }
                        """)
        );
    }

    @Test
    void shouldRejectInvalidDescriptionType() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "description": []
                        }
                        """)
        );
    }

    @Test
    void shouldRejectInvalidThumbnailUrlType() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "thumbnailUrl": {}
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedCourseId() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "id": 1,
                            "courseCode": "CS101",
                            "title": "Computer Science"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedInstructorId() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "instructorId": 5
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedCourseStatus() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "status": "PUBLISHED"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectUnknownCreateField() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "unknown": "value"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateCreateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "First",
                            "title": "Second"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectMalformedCreateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate(
                        "{\"courseCode\":"
                )
        );
    }

    @Test
    void shouldRejectNonObjectCreateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseCreate("[]")
        );
    }

    // ==========================================
    // UPDATE COURSE REQUEST
    // ==========================================

    @Test
    void shouldParseCompleteUpdateRequest() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {
                            "courseCode": "CS102",
                            "title": "Updated Course",
                            "description": "Updated description",
                            "thumbnailUrl": "https://example.com/new.png"
                        }
                        """);

        assertTrue(request.courseCode().hasValue());
        assertTrue(request.title().hasValue());
        assertTrue(request.description().hasValue());
        assertTrue(request.thumbnailUrl().hasValue());

        assertEquals("CS102", request.courseCode().value());
        assertEquals("Updated Course", request.title().value());

        assertEquals(
                "Updated description",
                request.description().value()
        );

        assertEquals(
                "https://example.com/new.png",
                request.thumbnailUrl().value()
        );
    }

    @Test
    void shouldParseTitleOnlyUpdate() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": "Updated Course"}
                        """);

        assertTrue(request.title().hasValue());
        assertEquals("Updated Course", request.title().value());

        assertTrue(request.courseCode().isAbsent());
        assertTrue(request.description().isAbsent());
        assertTrue(request.thumbnailUrl().isAbsent());
    }

    @Test
    void shouldParseCourseCodeOnlyUpdate() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"courseCode": "CS102"}
                        """);

        assertTrue(request.courseCode().hasValue());
        assertEquals("CS102", request.courseCode().value());

        assertTrue(request.title().isAbsent());
        assertTrue(request.description().isAbsent());
        assertTrue(request.thumbnailUrl().isAbsent());
    }

    @Test
    void shouldPreserveExplicitNullDescription() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"description": null}
                        """);

        assertTrue(request.description().isExplicitNull());
        assertTrue(request.courseCode().isAbsent());
        assertTrue(request.title().isAbsent());
        assertTrue(request.thumbnailUrl().isAbsent());
    }

    @Test
    void shouldPreserveExplicitNullThumbnailUrl() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"thumbnailUrl": null}
                        """);

        assertTrue(request.thumbnailUrl().isExplicitNull());
    }

    @Test
    void shouldPreserveExplicitNullCourseCodeForValidation() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"courseCode": null}
                        """);

        assertTrue(request.courseCode().isExplicitNull());
        assertFalse(request.isCourseCodeValid());
    }

    @Test
    void shouldPreserveExplicitNullTitleForValidation() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        assertTrue(request.title().isExplicitNull());
        assertFalse(request.isTitleValid());
    }

    @Test
    void shouldNormalizeUpdatedCourseCode() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"courseCode": " cs102 "}
                        """);

        assertEquals("CS102", request.courseCode().value());
    }

    @Test
    void shouldNormalizeUpdatedTitle() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": " Updated Course "}
                        """);

        assertEquals(
                "Updated Course",
                request.title().value()
        );
    }

    @Test
    void shouldPreserveUpdatedDescriptionFormatting() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"description": "  Updated description  "}
                        """);

        assertEquals(
                "  Updated description  ",
                request.description().value()
        );
    }

    @Test
    void shouldRejectEmptyUpdateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("{}")
        );
    }

    @Test
    void shouldRejectUnknownUpdateField() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
                        {"unknown": "value"}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateStatus() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
                        {"status": "ARCHIVED"}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateInstructor() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
                        {"instructorId": 10}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateTimestamp() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
                        {"updatedAt": "2026-12-20T10:00:00Z"}
                        """)
        );
    }

    @Test
    void shouldRejectNumericUpdateTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
                        {"title": 123}
                        """)
        );
    }

    @Test
    void shouldRejectBooleanUpdateCourseCode() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
                        {"courseCode": true}
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateUpdateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate("""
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
                () -> CourseRequestParser.parseUpdate(
                        "{\"title\":\"Updated\"} {}"
                )
        );
    }

    @Test
    void shouldRejectNullUpdateBody() {

        assertThrows(
                InvalidRequestException.class,
                () -> CourseRequestParser.parseUpdate(null)
        );
    }
}