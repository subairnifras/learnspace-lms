package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.module.ModuleResponse;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Module;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ModuleMapper.
 *
 * Verifies module entity mapping,
 * parent course identification and null safety.
 */
class ModuleMapperTest {

    private ModuleMapper moduleMapper;

    private Module module;

    private Course course;

    private final Instant createdAt =
            Instant.parse("2026-01-01T10:00:00Z");

    private final Instant updatedAt =
            Instant.parse("2026-01-02T10:00:00Z");

    @BeforeEach
    void setUp() {

        moduleMapper = new ModuleMapper();

        module = mock(Module.class);

        course = mock(Course.class);

        when(module.getId()).thenReturn(20L);
        when(module.getCourse()).thenReturn(course);
        when(module.getTitle()).thenReturn("Java Fundamentals");
        when(module.getDescription())
                .thenReturn("Introduction to Java fundamentals.");
        when(module.getSortOrder()).thenReturn(1);
        when(module.getCreatedAt()).thenReturn(createdAt);
        when(module.getUpdatedAt()).thenReturn(updatedAt);

        when(course.getId()).thenReturn(10L);
    }

    // ==========================================
    // Module response mapping
    // ==========================================

    @Test
    void toResponseShouldMapAllModuleFields() {

        ModuleResponse response =
                moduleMapper.toResponse(module);

        assertAll(
                () -> assertEquals(20L, response.id()),
                () -> assertEquals(10L, response.courseId()),
                () -> assertEquals(
                        "Java Fundamentals",
                        response.title()
                ),
                () -> assertEquals(
                        "Introduction to Java fundamentals.",
                        response.description()
                ),
                () -> assertEquals(1, response.sortOrder()),
                () -> assertEquals(createdAt, response.createdAt()),
                () -> assertEquals(updatedAt, response.updatedAt())
        );
    }

    @Test
    void toResponseShouldMapParentCourseIdentifier() {

        ModuleResponse response =
                moduleMapper.toResponse(module);

        assertEquals(10L, response.courseId());

        verify(module, times(2)).getCourse();

        verify(course).getId();
    }

    @Test
    void toResponseShouldPreserveNullDescription() {

        when(module.getDescription()).thenReturn(null);

        ModuleResponse response =
                moduleMapper.toResponse(module);

        assertNull(response.description());
    }

    // ==========================================
    // Null safety
    // ==========================================

    @Test
    void toResponseShouldRejectNullModule() {

        assertThrows(
                NullPointerException.class,
                () -> moduleMapper.toResponse(null)
        );
    }

    @Test
    void toResponseShouldRejectNullParentCourse() {

        when(module.getCourse()).thenReturn(null);

        assertThrows(
                NullPointerException.class,
                () -> moduleMapper.toResponse(module)
        );
    }
}