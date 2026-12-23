package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.ProgressResourceNotFoundException;
import com.learnspace.lms.exception.ReadOnlyProgressException;
import com.learnspace.lms.security.CustomUserDetails;
import org.springframework.stereotype.Service;

/** Apply inside the caller's transaction. Use locked course and enrollment rows for writes. */
@Service
public class LessonProgressAccessService {

    private final EnrollmentAccessService access;

    public LessonProgressAccessService(EnrollmentAccessService access) {
        this.access = access;
    }

    /** Scope self-service queries to this ID, including for administrators with a student role. */
    public long requireStudentId() {
        return access.requireStudentId();
    }

    public void requireCourseRead(Course course, Enrollment enrollment) {
        long studentId = requireStudentId();
        if (!visible(course) || enrollment == null
                || enrollment.getStudent().getId() != studentId
                || !course.getId().equals(enrollment.getCourse().getId())
                || !CourseAccessService.ELIGIBLE_ENROLLMENTS.contains(enrollment.getStatus())) {
            throw new ProgressResourceNotFoundException();
        }
    }

    public void requireLessonRead(Course course, Enrollment enrollment, long lessonId, Lesson lesson) {
        requireCourseRead(course, enrollment);
        if (lesson == null || !lesson.isPublished() || lesson.getId() != lessonId
                || !course.getId().equals(lesson.getCourse().getId())
                || !course.getId().equals(lesson.getModule().getCourse().getId())) {
            throw new ProgressResourceNotFoundException();
        }
    }

    /** Check before every mutation, even if the requested state already matches. */
    public void requireLessonWrite(Course course, Enrollment enrollment, long lessonId, Lesson lesson) {
        requireLessonRead(course, enrollment, lessonId, lesson);
        if (course.getStatus() != CourseStatus.PUBLISHED || enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ReadOnlyProgressException();
        }
    }

    /** Call before course lookup so missing roles are rejected independently of course existence. */
    public CustomUserDetails requireReportViewer() {
        return access.requireRosterViewer();
    }

    public void requireCourseReport(Course course) {
        var viewer = requireReportViewer();
        if (!visible(course) || (!viewer.getRoles().contains(RoleName.ADMIN)
                && !viewer.getId().equals(course.getInstructor().getId()))) {
            throw new ProgressResourceNotFoundException();
        }
    }

    public void requireAdmin() {
        access.requireAdmin();
    }

    private boolean visible(Course course) {
        return course != null && CourseAccessService.LEARNING_STATUSES.contains(course.getStatus());
    }
}
