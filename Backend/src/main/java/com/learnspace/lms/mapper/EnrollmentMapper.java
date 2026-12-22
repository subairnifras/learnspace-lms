package com.learnspace.lms.mapper;

import com.learnspace.lms.dto.enrollment.EnrollmentResponse;
import com.learnspace.lms.dto.enrollment.EnrollmentSummaryResponse;
import com.learnspace.lms.dto.enrollment.StudentSummaryResponse;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import org.springframework.stereotype.Component;

import java.util.Objects;

/** Self-service mappings omit student data. Callers must authorize oversight before mapping. */
@Component
public final class EnrollmentMapper {

    public EnrollmentResponse toResponse(Enrollment enrollment) {
        return detail(enrollment, null);
    }

    public EnrollmentSummaryResponse toSummaryResponse(Enrollment enrollment) {
        return summary(enrollment, null);
    }

    public EnrollmentResponse toOversightResponse(Enrollment enrollment, long viewerId) {
        if (viewerId <= 0) {
            throw new IllegalArgumentException("Viewer ID must be positive");
        }
        User student = enrollment.getStudent();
        return detail(enrollment, student.getId() == viewerId ? null : toStudentSummary(student));
    }

    public EnrollmentSummaryResponse toRosterSummary(Enrollment enrollment) {
        return summary(enrollment, toStudentSummary(enrollment.getStudent()));
    }

    public StudentSummaryResponse toStudentSummary(User student) {
        Objects.requireNonNull(student, "Student is required");
        return new StudentSummaryResponse(student.getId(), student.getFirstName(), student.getLastName());
    }

    private EnrollmentResponse detail(Enrollment enrollment, StudentSummaryResponse student) {
        Course course = enrollment.getCourse();
        return new EnrollmentResponse(enrollment.getId(), course.getId(), course.getCourseCode(),
                course.getTitle(), enrollment.getStatus(), enrollment.getEnrolledAt(),
                enrollment.getCompletedAt(), student);
    }

    private EnrollmentSummaryResponse summary(Enrollment enrollment, StudentSummaryResponse student) {
        Course course = enrollment.getCourse();
        return new EnrollmentSummaryResponse(enrollment.getId(), course.getId(), course.getCourseCode(),
                course.getTitle(), enrollment.getStatus(), enrollment.getEnrolledAt(),
                enrollment.getCompletedAt(), student);
    }
}
