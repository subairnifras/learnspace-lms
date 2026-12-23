package com.learnspace.lms.service;

import com.learnspace.lms.dto.assignment.AssignmentResponse;
import com.learnspace.lms.dto.assignment.AssignmentSummaryResponse;
import com.learnspace.lms.dto.assignment.CreateAssignmentRequest;
import com.learnspace.lms.dto.assignment.UpdateAssignmentRequest;
import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.exception.AssignmentDependencyConflictException;
import com.learnspace.lms.exception.AssignmentResourceNotFoundException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.mapper.AssignmentMapper;
import com.learnspace.lms.repository.AssignmentRepository;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.service.AssignmentQueryPolicy.Listing;
import com.learnspace.lms.service.AssignmentQueryPolicy.Query;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class AssignmentService {
    private final CourseRepository courses;
    private final AssignmentRepository assignments;
    private final AssignmentAccessService access;
    private final AssignmentLifecyclePolicy lifecycle;
    private final AssignmentMapper mapper;
    private final Clock clock;

    public AssignmentService(CourseRepository courses, AssignmentRepository assignments,
                             AssignmentAccessService access, AssignmentLifecyclePolicy lifecycle,
                             AssignmentMapper mapper, Clock clock) {
        this.courses = courses;
        this.assignments = assignments;
        this.access = access;
        this.lifecycle = lifecycle;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssignmentResponse createAssignment(long courseId, CreateAssignmentRequest request) {
        Course course = lockCourse(courseId);
        access.requireWritableCourse(course);
        Instant now = now();
        return save(lifecycle.createDraft(course, request, now), now);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssignmentResponse updateAssignment(long courseId, long assignmentId, UpdateAssignmentRequest patch) {
        Assignment assignment = lockAssignment(courseId, assignmentId);
        Instant now = now();
        lifecycle.update(assignment, patch, now);
        return save(assignment, now);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssignmentResponse publishAssignment(long courseId, long assignmentId) {
        Assignment assignment = lockAssignment(courseId, assignmentId);
        Instant now = now();
        lifecycle.publish(assignment, now);
        return save(assignment, now);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AssignmentResponse unpublishAssignment(long courseId, long assignmentId) {
        Assignment assignment = lockAssignment(courseId, assignmentId);
        Instant now = now();
        lifecycle.unpublish(assignment);
        return save(assignment, now);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteAssignment(long courseId, long assignmentId) {
        Assignment assignment = lockAssignment(courseId, assignmentId);
        lifecycle.requireDeletable(assignment);
        try {
            assignments.delete(assignment);
            assignments.flush();
        } catch (DataIntegrityViolationException ex) {
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation
                        && "23503".equals(violation.getSQLState())
                        && ("fk_submissions_assignment".equals(violation.getConstraintName())
                        || "fk_submissions_assignment_course".equals(violation.getConstraintName()))) {
                    throw new AssignmentDependencyConflictException(ex);
                }
            }
            throw ex;
        }
    }

    public AssignmentResponse getAssignment(long courseId, long assignmentId) {
        validateId(assignmentId, "assignmentId");
        Course course = readCourse(courseId);
        var scope = access.requireCourseRead(course);
        var result = switch (scope) {
            case ADMIN -> assignments.findByIdAndCourse_Id(assignmentId, courseId);
            case OWNER -> assignments.findInstructorAssignment(access.requireInstructorId(), courseId, assignmentId);
            case STUDENT -> assignments.findStudentAssignment(access.requireStudentId(), courseId, assignmentId);
        };
        Assignment assignment = result.orElseThrow(AssignmentResourceNotFoundException::new);
        access.requireScopedAssignment(scope, course, assignmentId, assignment);
        return mapper.toResponse(assignment, now());
    }

    public PageResponse<AssignmentSummaryResponse> getCourseAssignments(
            long courseId, MultiValueMap<String, String> params) {
        var scope = access.requireCourseRead(readCourse(courseId));
        Query q = AssignmentQueryPolicy.parse(Listing.COURSE, params);
        Instant now = now();
        var rows = switch (scope) {
            case ADMIN -> adminPage(courseId, q, now);
            case OWNER -> assignments.findInstructorAssignments(access.requireInstructorId(), courseId,
                    q.status(), now, q.search(), q.dueFrom(), q.dueTo(), q.page());
            case STUDENT -> studentPage(access.requireStudentId(), courseId, q, now);
        };
        return summaries(rows, now);
    }

    public PageResponse<AssignmentSummaryResponse> getMyAssignments(MultiValueMap<String, String> params) {
        long studentId = access.requireStudentId();
        Query q = AssignmentQueryPolicy.parse(Listing.MY, params);
        Instant now = now();
        return summaries(studentPage(studentId, q.courseId(), q, now), now);
    }

    public PageResponse<AssignmentSummaryResponse> getUpcomingAssignments(MultiValueMap<String, String> params) {
        long studentId = access.requireStudentId();
        Query q = AssignmentQueryPolicy.parse(Listing.UPCOMING, params);
        Instant now = now();
        return summaries(assignments.findUpcomingAssignments(studentId, q.courseId(), now,
                q.search(), q.dueFrom(), q.dueTo(), q.page()), now);
    }

    public PageResponse<AssignmentSummaryResponse> getAdminAssignments(MultiValueMap<String, String> params) {
        access.requireAdmin();
        Query q = AssignmentQueryPolicy.parse(Listing.ADMIN, params);
        Instant now = now();
        return summaries(adminPage(q.courseId(), q, now), now);
    }

    private Page<Assignment> adminPage(Long courseId, Query q, Instant now) {
        return assignments.findAdminAssignments(courseId, q.instructorId(), q.status(), now,
                q.search(), q.dueFrom(), q.dueTo(), q.page());
    }

    private Page<Assignment> studentPage(long studentId, Long courseId, Query q, Instant now) {
        return assignments.findStudentAssignments(studentId, courseId, q.status(), now,
                q.search(), q.dueFrom(), q.dueTo(), q.page());
    }

    private PageResponse<AssignmentSummaryResponse> summaries(Page<Assignment> rows, Instant now) {
        return PageResponse.from(rows.map(row -> mapper.toSummaryResponse(row, now)));
    }

    private Course readCourse(long courseId) {
        access.requireViewer();
        validateId(courseId, "courseId");
        return courses.findById(courseId).orElseThrow(AssignmentResourceNotFoundException::new);
    }

    private Course lockCourse(long courseId) {
        long owner = access.requireInstructorId();
        validateId(courseId, "courseId");
        Course course = courses.lockOwnedCourse(courseId, owner).orElseThrow(AssignmentResourceNotFoundException::new);
        // Never wait on the submission trigger's guard while holding an assignment row.
        // Creation also waits here, before evaluating the replacement or initial deadline.
        assignments.lockGradeValidationGuard();
        return course;
    }

    // All write locks precede the clock read, lifecycle checks and dependency queries.
    private Assignment lockAssignment(long courseId, long assignmentId) {
        validateId(assignmentId, "assignmentId");
        Course course = lockCourse(courseId);
        Assignment assignment = assignments.lockAssignment(courseId, assignmentId)
                .orElseThrow(AssignmentResourceNotFoundException::new);
        access.requireAssignmentWrite(course, assignmentId, assignment);
        return assignment;
    }

    private AssignmentResponse save(Assignment assignment, Instant now) {
        return mapper.toResponse(assignments.saveAndFlush(assignment), now);
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private static void validateId(long id, String field) {
        if (id <= 0) {
            throw new RequestValidationException(List.of(new FieldValidationError(field, "Identifier must be positive")));
        }
    }
}
