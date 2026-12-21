package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.course.CourseResponse;
import com.learnspace.lms.dto.course.CourseSummaryResponse;
import com.learnspace.lms.dto.course.InstructorSummaryResponse;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.User;

import com.learnspace.lms.enums.CourseStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CourseMapper.
 *
 * Verifies entity-to-response mapping,
 * null safety and sensitive information protection.
 */
class CourseMapperTest {

    private CourseMapper courseMapper;

    private Course course;

    private User instructor;

    private final Instant createdAt =
            Instant.parse("2026-01-01T10:00:00Z");

    private final Instant updatedAt =
            Instant.parse("2026-01-02T10:00:00Z");

    @BeforeEach
    void setUp() {

        courseMapper = new CourseMapper();

        course = mock(Course.class);

        instructor = mock(User.class);

        when(course.getId()).thenReturn(1L);
        when(course.getCourseCode()).thenReturn("JAVA101");
        when(course.getTitle()).thenReturn("Java Programming");
        when(course.getDescription())
                .thenReturn("Introduction to Java.");
        when(course.getThumbnailUrl())
                .thenReturn("https://example.com/java.png");
        when(course.getStatus()).thenReturn(CourseStatus.DRAFT);
        when(course.getInstructor()).thenReturn(instructor);
        when(course.getCreatedAt()).thenReturn(createdAt);
        when(course.getUpdatedAt()).thenReturn(updatedAt);

        when(instructor.getId()).thenReturn(10L);
        when(instructor.getFirstName()).thenReturn("John");
        when(instructor.getLastName()).thenReturn("Smith");
        when(instructor.getEmail())
                .thenReturn("john@example.com");
        when(instructor.getPasswordHash())
                .thenReturn("sensitive-password-hash");
    }

    // ==========================================
    // Complete course response mapping
    // ==========================================

    @Test
    void toResponseShouldMapAllCourseFields() {

        CourseResponse response =
                courseMapper.toResponse(course);

        assertAll(
                () -> assertEquals(1L, response.id()),
                () -> assertEquals("JAVA101", response.courseCode()),
                () -> assertEquals(
                        "Java Programming",
                        response.title()
                ),
                () -> assertEquals(
                        "Introduction to Java.",
                        response.description()
                ),
                () -> assertEquals(
                        "https://example.com/java.png",
                        response.thumbnailUrl()
                ),
                () -> assertEquals(
                        CourseStatus.DRAFT,
                        response.status()
                ),
                () -> assertEquals(createdAt, response.createdAt()),
                () -> assertEquals(updatedAt, response.updatedAt())
        );
    }

    @Test
    void toResponseShouldMapInstructorSummary() {

        CourseResponse response =
                courseMapper.toResponse(course);

        InstructorSummaryResponse instructorResponse =
                response.instructor();

        assertAll(
                () -> assertEquals(10L, instructorResponse.id()),
                () -> assertEquals(
                        "John",
                        instructorResponse.firstName()
                ),
                () -> assertEquals(
                        "Smith",
                        instructorResponse.lastName()
                )
        );
    }

    @Test
    void toResponseShouldRejectNullCourse() {

        assertThrows(
                NullPointerException.class,
                () -> courseMapper.toResponse(null)
        );
    }

    // ==========================================
    // Course summary mapping
    // ==========================================

    @Test
    void toSummaryResponseShouldMapAllSummaryFields() {

        CourseSummaryResponse response =
                courseMapper.toSummaryResponse(course);

        assertAll(
                () -> assertEquals(1L, response.id()),
                () -> assertEquals("JAVA101", response.courseCode()),
                () -> assertEquals(
                        "Java Programming",
                        response.title()
                ),
                () -> assertEquals(
                        "https://example.com/java.png",
                        response.thumbnailUrl()
                ),
                () -> assertEquals(
                        CourseStatus.DRAFT,
                        response.status()
                ),
                () -> assertNotNull(response.instructor())
        );
    }

    @Test
    void toSummaryResponseShouldRejectNullCourse() {

        assertThrows(
                NullPointerException.class,
                () -> courseMapper.toSummaryResponse(null)
        );
    }

    // ==========================================
    // Instructor summary mapping
    // ==========================================

    @Test
    void toInstructorSummaryShouldMapPublicInformation() {

        InstructorSummaryResponse response =
                courseMapper.toInstructorSummary(instructor);

        assertAll(
                () -> assertEquals(10L, response.id()),
                () -> assertEquals(
                        "John",
                        response.firstName()
                ),
                () -> assertEquals(
                        "Smith",
                        response.lastName()
                )
        );
    }

    @Test
    void toInstructorSummaryShouldRejectNullInstructor() {

        assertThrows(
                NullPointerException.class,
                () -> courseMapper.toInstructorSummary(null)
        );
    }

    @Test
    void instructorSummaryShouldNotExposeSensitiveInformation() {

        InstructorSummaryResponse response =
                courseMapper.toInstructorSummary(instructor);

        String responseText = response.toString();

        assertEquals(
                "InstructorSummaryResponse[redacted]",
                responseText
        );

        assertFalse(
                responseText.contains("john@example.com")
        );

        assertFalse(
                responseText.contains("sensitive-password-hash")
        );
    }
}