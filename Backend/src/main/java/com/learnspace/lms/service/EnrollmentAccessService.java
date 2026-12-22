package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.security.CustomUserDetails;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Use within the caller's transaction, after acquiring the relevant locks for writes. */
@Service
public class EnrollmentAccessService {

    private final CourseAccessService courses;
    private final EnrollmentRepository enrollments;

    public EnrollmentAccessService(CourseAccessService courses, EnrollmentRepository enrollments) {
        this.courses = courses;
        this.enrollments = enrollments;
    }

    public long requireStudentId() {
        return courses.requireStudentId();
    }

    public void requireAdmin() {
        courses.requireAdmin();
    }

    public Enrollment requireDetail(long enrollmentId) {
        CustomUserDetails viewer = courses.currentUser();
        if (viewer.getRoles().contains(RoleName.ADMIN)) {
            return enrollments.findById(enrollmentId).orElseThrow(ResourceNotFoundException::new);
        }
        Optional<Enrollment> record = Optional.empty();
        if (viewer.getRoles().contains(RoleName.STUDENT)) {
            record = enrollments.findStudentRecord(viewer.getId(), enrollmentId);
        }
        if (record.isEmpty() && viewer.getRoles().contains(RoleName.INSTRUCTOR)) {
            record = enrollments.findByIdAndCourse_Instructor_Id(enrollmentId, viewer.getId());
        }
        return record.orElseThrow(ResourceNotFoundException::new);
    }

    /** Check the role before looking up the course to avoid disclosing its existence. */
    public CustomUserDetails requireRosterViewer() {
        CustomUserDetails viewer = courses.currentUser();
        if (!viewer.getRoles().contains(RoleName.ADMIN)
                && !viewer.getRoles().contains(RoleName.INSTRUCTOR)) {
            throw new AccessDeniedException("Roster access denied");
        }
        return viewer;
    }

    public void requireRosterAccess(Course course) {
        CustomUserDetails viewer = requireRosterViewer();
        if (!viewer.getRoles().contains(RoleName.ADMIN)
                && !viewer.getId().equals(course.getInstructor().getId())) {
            throw new ResourceNotFoundException();
        }
    }

    public void requireEnrollmentAllowed(Course course) {
        long studentId = requireStudentId();
        courses.requireCourseRead(course);
        requirePublished(course);
        rejectSelfEnrollment(course, studentId);
    }

    public void requireCancellationAllowed(Enrollment enrollment) {
        requireTransition(enrollment, EnrollmentStatus.ACTIVE);
    }

    public void requireReactivationAllowed(Enrollment enrollment) {
        long studentId = requireTransition(enrollment, EnrollmentStatus.CANCELLED);
        rejectSelfEnrollment(enrollment.getCourse(), studentId);
    }

    private long requireTransition(Enrollment enrollment, EnrollmentStatus expected) {
        long studentId = requireStudentId();
        if (studentId != enrollment.getStudent().getId()
                || enrollment.getCourse().getStatus() == CourseStatus.DRAFT) {
            throw new ResourceNotFoundException();
        }
        requirePublished(enrollment.getCourse());
        if (enrollment.getStatus() != expected) {
            throw new InvalidResourceStateException();
        }
        return studentId;
    }

    private void requirePublished(Course course) {
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new InvalidResourceStateException();
        }
    }

    private void rejectSelfEnrollment(Course course, long studentId) {
        if (course.getInstructor().getId() == studentId) {
            throw new AccessDeniedException("Cannot enroll in your own course");
        }
    }
}
