package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.lesson.LessonResponse;
import com.learnspace.lms.dto.lesson.LessonSummaryResponse;

import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.Course;

import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Maps lesson entities to API response DTOs.
 *
 * Parent relationships are represented using
 * identifiers rather than exposing JPA entities.
 *
 * Sensitive or unnecessary entity information
 * is excluded from lightweight responses.
 */
@Component
public final class LessonMapper {

    /**
     * Maps a lesson entity to a complete lesson response.
     *
     * Includes lesson content, resource information,
     * publication status and parent identifiers.
     */
    public LessonResponse toResponse(Lesson lesson) {

        Objects.requireNonNull(
                lesson,
                "Lesson is required."
        );

        Module module = Objects.requireNonNull(
                lesson.getModule(),
                "Lesson module is required."
        );

        Course course = Objects.requireNonNull(
                lesson.getCourse(),
                "Lesson course is required."
        );

        return new LessonResponse(
                lesson.getId(),
                module.getId(),
                course.getId(),
                lesson.getTitle(),
                lesson.getContent(),
                lesson.getVideoUrl(),
                lesson.getResourceUrl(),
                lesson.getDurationMinutes(),
                lesson.getSortOrder(),
                lesson.isPublished(),
                lesson.getCreatedAt(),
                lesson.getUpdatedAt()
        );
    }

    /**
     * Maps a lesson entity to a lightweight summary.
     *
     * Lesson content, video URLs, resource URLs
     * and timestamps are intentionally excluded.
     */
    public LessonSummaryResponse toSummaryResponse(
            Lesson lesson
    ) {

        Objects.requireNonNull(
                lesson,
                "Lesson is required."
        );

        Module module = Objects.requireNonNull(
                lesson.getModule(),
                "Lesson module is required."
        );

        return new LessonSummaryResponse(
                lesson.getId(),
                module.getId(),
                lesson.getTitle(),
                lesson.getDurationMinutes(),
                lesson.getSortOrder(),
                lesson.isPublished()
        );
    }
}