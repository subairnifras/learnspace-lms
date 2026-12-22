package com.learnspace.lms.service;

import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.enrollment.EnrollmentResponse;
import com.learnspace.lms.dto.enrollment.EnrollmentSummaryResponse;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.DuplicateEnrollmentException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.mapper.EnrollmentMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireStudent;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final CourseRepository courses;
    private final UserRepository users;
    private final EnrollmentAccessService access;
    private final CourseAccessService courseAccess;
    private final EnrollmentMapper mapper;

    public EnrollmentService(EnrollmentRepository enrollments, CourseRepository courses,
            UserRepository users, EnrollmentAccessService access, CourseAccessService courseAccess,
            EnrollmentMapper mapper) {
        this.enrollments = enrollments;
        this.courses = courses;
        this.users = users;
        this.access = access;
        this.courseAccess = courseAccess;
        this.mapper = mapper;
    }

    @Transactional
    @RequireStudent
    public EnrollmentResponse enroll(long courseId) {
        long studentId = access.requireStudentId();
        positive(courseId, "courseId");
        Course course = lockCourse(courseId);
        access.requireEnrollmentAllowed(course);
        if (enrollments.existsByStudent_IdAndCourse_Id(studentId, courseId)) {
            throw new DuplicateEnrollmentException();
        }
        var student = users.findById(studentId).orElseThrow(ResourceNotFoundException::new);
        try {
            return mapper.toResponse(enrollments.saveAndFlush(new Enrollment(student, course)));
        } catch (DataIntegrityViolationException ex) {
            for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation
                        && "23505".equals(violation.getSQLState())
                        && "uk_enrollments_student_course".equals(violation.getConstraintName())) {
                    throw new DuplicateEnrollmentException(ex);
                }
            }
            throw ex;
        }
    }

    @Transactional
    @RequireStudent
    public EnrollmentResponse cancel(long enrollmentId) {
        Enrollment record = lockOwnRecord(enrollmentId);
        access.requireCancellationAllowed(record);
        record.cancel();
        enrollments.flush();
        return mapper.toResponse(record);
    }

    @Transactional
    @RequireStudent
    public EnrollmentResponse reactivate(long enrollmentId) {
        Enrollment record = lockOwnRecord(enrollmentId);
        access.requireReactivationAllowed(record);
        record.reactivate();
        enrollments.flush();
        return mapper.toResponse(record);
    }

    private Course lockCourse(long courseId) {
        return courses.lockForEnrollment(courseId).orElseThrow(ResourceNotFoundException::new);
    }

    private Enrollment lockOwnRecord(long id) {
        long studentId = access.requireStudentId();
        positive(id, "enrollmentId");
        // Resolve only the parent ID before locking to avoid caching stale enrollment state.
        long courseId = enrollments.findCourseIdForStudent(id, studentId)
                .orElseThrow(ResourceNotFoundException::new);
        Course locked = lockCourse(courseId);
        return enrollments.lockForStudent(id, studentId, courseId)
                .filter(e -> e.getId() == id && e.getStudent().getId() == studentId
                        && locked.getId() == courseId && e.getCourse().getId() == courseId)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @PreAuthorize("hasAnyRole('STUDENT','INSTRUCTOR','ADMIN')")
    public EnrollmentResponse getEnrollment(long enrollmentId) {
        long viewer = courseAccess.currentUser().getId();
        positive(enrollmentId, "enrollmentId");
        return mapper.toOversightResponse(access.requireDetail(enrollmentId), viewer);
    }

    @RequireStudent
    public EnrollmentResponse getMyEnrollment(long courseId) {
        long student = access.requireStudentId();
        positive(courseId, "courseId");
        return mapper.toResponse(enrollments.findStudentCourseRecord(student, courseId)
                .orElseThrow(ResourceNotFoundException::new));
    }

    @RequireStudent
    public PageResponse<EnrollmentSummaryResponse> getMyEnrollments(EnrollmentStatus status,
            String search, Integer page, Integer size, String sortBy, String direction) {
        long student = access.requireStudentId();
        var pageable = EnrollmentQueryPolicy.pageRequest(page, size, sortBy, direction);
        return PageResponse.from(enrollments.findStudentHistory(student, status,
                EnrollmentQueryPolicy.search(search), pageable).map(mapper::toSummaryResponse));
    }

    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public PageResponse<EnrollmentSummaryResponse> getCourseEnrollments(long courseId,
            EnrollmentStatus status, Integer page, Integer size, String sortBy, String direction) {
        var viewer = access.requireRosterViewer();
        positive(courseId, "courseId");
        var pageable = EnrollmentQueryPolicy.pageRequest(page, size, sortBy, direction);
        access.requireRosterAccess(courses.findById(courseId).orElseThrow(ResourceNotFoundException::new));
        var records = viewer.getRoles().contains(RoleName.ADMIN)
                ? enrollments.findAdminEnrollments(null, courseId, null, status, null, pageable)
                : enrollments.findInstructorRoster(courseId, viewer.getId(), status, pageable);
        return PageResponse.from(records.map(mapper::toRosterSummary));
    }

    @RequireAdmin
    public PageResponse<EnrollmentSummaryResponse> getAdminEnrollments(Long studentId, Long courseId,
            Long instructorId, EnrollmentStatus status, String search,
            Integer page, Integer size, String sortBy, String direction) {
        access.requireAdmin();
        positive(studentId, "studentId");
        positive(courseId, "courseId");
        positive(instructorId, "instructorId");
        var pageable = EnrollmentQueryPolicy.pageRequest(page, size, sortBy, direction);
        return PageResponse.from(enrollments.findAdminEnrollments(studentId, courseId, instructorId,
                status, EnrollmentQueryPolicy.search(search), pageable).map(mapper::toRosterSummary));
    }

    private static void positive(Long id, String field) {
        if (id != null && id <= 0) {
            throw new RequestValidationException(List.of(
                    new FieldValidationError(field, "Identifier must be positive")));
        }
    }
}
