package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.lesson.LessonResponse;
import com.learnspace.lms.dto.lesson.LessonSummaryResponse;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.Module;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LessonMapperTest {

    private LessonMapper lessonMapper;

    private Lesson lesson;

    private Module module;

    private Course course;

    private Instant createdAt;

    private Instant updatedAt;

    @BeforeEach
    void setUp() {

        lessonMapper = new LessonMapper();

        lesson = mock(Lesson.class);

        module = mock(Module.class);

        course = mock(Course.class);

        createdAt = Instant.parse(
                "2026-01-01T10:00:00Z"
        );

        updatedAt = Instant.parse(
                "2026-01-02T10:00:00Z"
        );

        when(lesson.getId()).thenReturn(30L);

        when(lesson.getModule()).thenReturn(module);

        when(lesson.getCourse()).thenReturn(course);

        when(module.getId()).thenReturn(20L);

        when(course.getId()).thenReturn(10L);

        when(lesson.getTitle()).thenReturn("Introduction");

        when(lesson.getContent()).thenReturn("Lesson content");

        when(lesson.getVideoUrl()).thenReturn(
                "https://example.com/video"
        );

        when(lesson.getResourceUrl()).thenReturn(
                "https://example.com/resource"
        );

        when(lesson.getDurationMinutes()).thenReturn(15);

        when(lesson.getSortOrder()).thenReturn(1);

        when(lesson.isPublished()).thenReturn(true);

        when(lesson.getCreatedAt()).thenReturn(createdAt);

        when(lesson.getUpdatedAt()).thenReturn(updatedAt);
    }

    @Test
    void toResponseShouldMapAllLessonFields() {

        LessonResponse response =
                lessonMapper.toResponse(lesson);

        assertEquals(30L, response.id());

        assertEquals(20L, response.moduleId());

        assertEquals(10L, response.courseId());

        assertEquals("Introduction", response.title());

        assertEquals("Lesson content", response.content());

        assertEquals(
                "https://example.com/video",
                response.videoUrl()
        );

        assertEquals(
                "https://example.com/resource",
                response.resourceUrl()
        );

        assertEquals(15, response.durationMinutes());

        assertEquals(1, response.sortOrder());

        assertTrue(response.published());

        assertEquals(createdAt, response.createdAt());

        assertEquals(updatedAt, response.updatedAt());
    }

    @Test
    void toResponseShouldMapParentIdentifiers() {

        LessonResponse response =
                lessonMapper.toResponse(lesson);

        assertEquals(20L, response.moduleId());

        assertEquals(10L, response.courseId());

        verify(lesson).getModule();

        verify(lesson).getCourse();

        verify(module).getId();

        verify(course).getId();
    }

    @Test
    void toSummaryResponseShouldMapSummaryFields() {

        LessonSummaryResponse response =
                lessonMapper.toSummaryResponse(lesson);

        assertEquals(30L, response.id());

        assertEquals(20L, response.moduleId());

        assertEquals("Introduction", response.title());

        assertEquals(15, response.durationMinutes());

        assertEquals(1, response.sortOrder());

        assertTrue(response.published());
    }

    @Test
    void toSummaryResponseShouldExcludeSensitiveContent() {

        lessonMapper.toSummaryResponse(lesson);

        verify(lesson, never()).getContent();

        verify(lesson, never()).getVideoUrl();

        verify(lesson, never()).getResourceUrl();

        verify(lesson, never()).getCreatedAt();

        verify(lesson, never()).getUpdatedAt();
    }

    @Test
    void toResponseShouldPreservePublishedStatus() {

        when(lesson.isPublished()).thenReturn(true);

        LessonResponse response =
                lessonMapper.toResponse(lesson);

        assertTrue(response.published());
    }

    @Test
    void toResponseShouldPreserveUnpublishedStatus() {

        when(lesson.isPublished()).thenReturn(false);

        LessonResponse response =
                lessonMapper.toResponse(lesson);

        assertFalse(response.published());
    }

    @Test
    void toResponseShouldRejectNullLesson() {

        assertThrows(
                NullPointerException.class,
                () -> lessonMapper.toResponse(null)
        );
    }

    @Test
    void toResponseShouldRejectNullModule() {

        when(lesson.getModule()).thenReturn(null);

        assertThrows(
                NullPointerException.class,
                () -> lessonMapper.toResponse(lesson)
        );
    }

    @Test
    void toResponseShouldRejectNullCourse() {

        when(lesson.getCourse()).thenReturn(null);

        assertThrows(
                NullPointerException.class,
                () -> lessonMapper.toResponse(lesson)
        );
    }

    @Test
    void toSummaryResponseShouldRejectNullLesson() {

        assertThrows(
                NullPointerException.class,
                () -> lessonMapper.toSummaryResponse(null)
        );
    }

    @Test
    void toSummaryResponseShouldRejectNullModule() {

        when(lesson.getModule()).thenReturn(null);

        assertThrows(
                NullPointerException.class,
                () -> lessonMapper.toSummaryResponse(lesson)
        );
    }
}