package com.learnspace.lms.service;

import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.AssignmentResourceNotFoundException;
import com.learnspace.lms.exception.InvalidAssignmentStateException;
import com.learnspace.lms.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Resolve scope inside the caller's transaction before selecting a paged query. */
@Service
public class AssignmentAccessService {
    public enum Scope { ADMIN, OWNER, STUDENT }

    private final CourseAccessService courses;
    private final EnrollmentRepository enrollments;

    public AssignmentAccessService(CourseAccessService courses, EnrollmentRepository enrollments) {
        this.courses = courses;
        this.enrollments = enrollments;
    }

    /** Personal and upcoming queries always use this identity, even for combined roles. */
    public long requireStudentId() {
        return courses.requireStudentId();
    }

    public long requireInstructorId() {
        return courses.requireInstructorId();
    }

    public void requireAdmin() {
        courses.requireAdmin();
    }

    public void requireViewer() {
        courses.requireCatalogAccess();
    }

    public Scope requireCourseRead(Course course) {
        var user = courses.currentUser();
        if (course == null) {
            throw new AssignmentResourceNotFoundException();
        }
        var roles = user.getRoles();
        if (roles.contains(RoleName.ADMIN)) {
            return Scope.ADMIN;
        }
        if (roles.contains(RoleName.INSTRUCTOR) && user.getId().equals(course.getInstructor().getId())) {
            return Scope.OWNER;
        }
        if (roles.contains(RoleName.STUDENT) && CourseAccessService.LEARNING_STATUSES.contains(course.getStatus())
                && eligible(user.getId(), course, false)) {
            return Scope.STUDENT;
        }
        throw new AssignmentResourceNotFoundException();
    }

    public void requireAssignmentRead(Course course, long assignmentId, Assignment assignment) {
        requireScopedAssignment(requireCourseRead(course), course, assignmentId, assignment);
    }

    void requireScopedAssignment(Scope scope, Course course, long assignmentId, Assignment assignment) {
        requireChild(course, assignmentId, assignment);
        if (scope == Scope.STUDENT && !assignment.isPublished()) {
            throw new AssignmentResourceNotFoundException();
        }
    }

    /** For individual checks. Paged reads enforce these conditions in the upcoming query before counting. */
    public boolean isUpcoming(Assignment assignment, Instant now) {
        long studentId = requireStudentId();
        Course course = assignment.getCourse();
        return course.getStatus() == CourseStatus.PUBLISHED && assignment.isPublished()
                && assignment.getDueAt().isAfter(now) && eligible(studentId, course, true);
    }

    private boolean eligible(long studentId, Course course, boolean activeOnly) {
        return enrollments.findByStudent_IdAndCourse_Id(studentId, course.getId())
                .filter(e -> e.getStudent().getId() == studentId && course.getId().equals(e.getCourse().getId()))
                .filter(e -> activeOnly ? e.isActive() : CourseAccessService.ELIGIBLE_ENROLLMENTS.contains(e.getStatus()))
                .isPresent();
    }

    /** Use for creation after locking the owned course. */
    public void requireWritableCourse(Course course) {
        requireOwner(course);
        requireEditable(course);
    }

    /** Check both locked rows before revealing archival or other lifecycle conflicts. */
    public void requireAssignmentWrite(Course course, long assignmentId, Assignment assignment) {
        requireOwner(course);
        requireChild(course, assignmentId, assignment);
        requireEditable(course);
    }

    private void requireOwner(Course course) {
        long instructorId = requireInstructorId();
        if (course == null || course.getInstructor().getId() != instructorId) {
            throw new AssignmentResourceNotFoundException();
        }
    }

    private void requireChild(Course course, long assignmentId, Assignment assignment) {
        if (assignment == null || assignment.getId() != assignmentId
                || !course.getId().equals(assignment.getCourse().getId())) {
            throw new AssignmentResourceNotFoundException();
        }
    }

    private void requireEditable(Course course) {
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new InvalidAssignmentStateException();
        }
    }
}
