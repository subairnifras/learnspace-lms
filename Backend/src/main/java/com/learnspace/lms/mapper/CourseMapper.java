package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.course.CourseResponse;
import com.learnspace.lms.dto.course.CourseSummaryResponse;
import com.learnspace.lms.dto.course.InstructorSummaryResponse;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.User;

import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Maps course entities to public API response DTOs.
 *
 * Sensitive instructor information is intentionally
 * excluded from all mapped responses.
 */
@Component
public final class CourseMapper {

    /**
     * Maps a course entity to a complete course response.
     */
    public CourseResponse toResponse(Course course) {

        Objects.requireNonNull(
                course,
                "Course is required."
        );

        return new CourseResponse(
                course.getId(),
                course.getCourseCode(),
                course.getTitle(),
                course.getDescription(),
                course.getThumbnailUrl(),
                course.getStatus(),
                toInstructorSummary(course.getInstructor()),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }

    /**
     * Maps a course entity to a lightweight summary
     * for course listings.
     */
    public CourseSummaryResponse toSummaryResponse(
            Course course
    ) {

        Objects.requireNonNull(
                course,
                "Course is required."
        );

        return new CourseSummaryResponse(
                course.getId(),
                course.getCourseCode(),
                course.getTitle(),
                course.getThumbnailUrl(),
                course.getStatus(),
                toInstructorSummary(course.getInstructor())
        );
    }

    /**
     * Maps an instructor to a safe public summary.
     *
     * Email addresses, password hashes, roles and
     * account status are not exposed.
     */
    public InstructorSummaryResponse toInstructorSummary(
            User instructor
    ) {

        Objects.requireNonNull(
                instructor,
                "Instructor is required."
        );

        return new InstructorSummaryResponse(
                instructor.getId(),
                instructor.getFirstName(),
                instructor.getLastName()
        );
    }
}