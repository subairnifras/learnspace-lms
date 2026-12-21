package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.security.authorization.RequireStudent;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Apply to scoped entities inside the caller's transaction. For writes,
 * check the locked course before changing it or any of its children.
 */
@Service
public class CourseAccessService {

    public enum LessonVisibility { ALL, PUBLISHED_ONLY }

    public static final Set<CourseStatus> LEARNING_STATUSES =
            Set.of(CourseStatus.PUBLISHED, CourseStatus.ARCHIVED);
    public static final Set<EnrollmentStatus> ELIGIBLE_ENROLLMENTS =
            Set.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED);

    private final EnrollmentRepository enrollments;

    public CourseAccessService(EnrollmentRepository enrollments) {
        this.enrollments = enrollments;
    }

    public void requireCatalogAccess() {
        currentUser();
    }

    @RequireInstructor
    public long requireInstructorId() {
        return requireRole(RoleName.INSTRUCTOR).getId();
    }

    @RequireStudent
    public long requireStudentId() {
        return requireRole(RoleName.STUDENT).getId();
    }

    @RequireAdmin
    public void requireAdmin() {
        requireRole(RoleName.ADMIN);
    }

    @RequireInstructor
    public void requireWritableCourse(Course course) {
        CustomUserDetails user = requireRole(RoleName.INSTRUCTOR);
        if (!owns(user, course)) {
            throw new ResourceNotFoundException();
        }
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new InvalidResourceStateException();
        }
    }

    public void requireCourseRead(Course course) {
        CustomUserDetails user = currentUser();
        if (course.getStatus() == CourseStatus.PUBLISHED || hasFullRead(user, course)) {
            return;
        }
        requireEnrollment(user, course);
    }

    /** Use the returned visibility when selecting the lesson list query. */
    public LessonVisibility requireLearningAccess(Course course) {
        CustomUserDetails user = currentUser();
        if (hasFullRead(user, course)) {
            return LessonVisibility.ALL;
        }
        requireEnrollment(user, course);
        return LessonVisibility.PUBLISHED_ONLY;
    }

    public void requireLessonRead(Course course, Long moduleId, Lesson lesson) {
        LessonVisibility visibility = requireLearningAccess(course);
        if (!course.getId().equals(lesson.getCourse().getId())
                || !lesson.getModule().getId().equals(moduleId)
                || (visibility == LessonVisibility.PUBLISHED_ONLY && !lesson.isPublished())) {
            throw new ResourceNotFoundException();
        }
    }

    private void requireEnrollment(CustomUserDetails user, Course course) {
        if (!user.getRoles().contains(RoleName.STUDENT)
                || !LEARNING_STATUSES.contains(course.getStatus())) {
            throw new ResourceNotFoundException();
        }
        enrollments.findByStudent_IdAndCourse_Id(user.getId(), course.getId())
                .filter(enrollment -> ELIGIBLE_ENROLLMENTS.contains(enrollment.getStatus()))
                .orElseThrow(ResourceNotFoundException::new);
    }

    private boolean hasFullRead(CustomUserDetails user, Course course) {
        return user.getRoles().contains(RoleName.ADMIN) || owns(user, course);
    }

    private boolean owns(CustomUserDetails user, Course course) {
        return user.getRoles().contains(RoleName.INSTRUCTOR)
                && user.getId().equals(course.getInstructor().getId());
    }

    private CustomUserDetails requireRole(RoleName role) {
        CustomUserDetails user = currentUser();
        if (!user.getRoles().contains(role)) {
            throw new AccessDeniedException("Required course role is missing");
        }
        return user;
    }

    private CustomUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || !(auth.getPrincipal() instanceof CustomUserDetails user)
                || !user.isEnabled() || !user.isAccountNonLocked()
                || !user.isAccountNonExpired() || !user.isCredentialsNonExpired()) {
            throw new InsufficientAuthenticationException("Active user required");
        }
        Set<RoleName> roles = user.getRoles();
        if (!auth.getAuthorities().containsAll(user.getAuthorities())
                || !(roles.contains(RoleName.ADMIN) || roles.contains(RoleName.INSTRUCTOR)
                || roles.contains(RoleName.STUDENT))) {
            throw new AccessDeniedException("Unsupported course permissions");
        }
        return user;
    }
}
