package com.learnspace.lms.service;

import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.dto.progress.CourseProgressResponse;
import com.learnspace.lms.dto.progress.LessonProgressResponse;
import com.learnspace.lms.dto.progress.ResumeResponse;
import com.learnspace.lms.dto.progress.StudentProgressResponse;
import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.ProgressResourceNotFoundException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.mapper.LessonProgressMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.LessonProgressRepository;
import com.learnspace.lms.repository.LessonProgressRepository.CourseRow;
import com.learnspace.lms.repository.LessonProgressRepository.StudentRow;
import com.learnspace.lms.repository.LessonRepository;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireStudent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.learnspace.lms.service.LessonProgressQueryPolicy.*;
import static com.learnspace.lms.service.LessonProgressQueryPolicy.Listing.*;

@Service
// Keep resume decisions and paginated reads consistent across multiple queries.
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class LessonProgressService {

    private enum Action { ACCESS, COMPLETE, INCOMPLETE }

    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final LessonRepository lessons;
    private final LessonProgressRepository progress;
    private final LessonProgressAccessService access;
    private final LessonProgressMapper mapper;
    private final ResumeLearningPolicy resume;

    public LessonProgressService(CourseRepository courses, EnrollmentRepository enrollments,
            LessonRepository lessons, LessonProgressRepository progress, LessonProgressAccessService access,
            LessonProgressMapper mapper, ResumeLearningPolicy resume) {
        this.courses = courses;
        this.enrollments = enrollments;
        this.lessons = lessons;
        this.progress = progress;
        this.access = access;
        this.mapper = mapper;
        this.resume = resume;
    }

    @RequireStudent
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LessonProgressResponse recordAccess(long lessonId) {
        return update(lessonId, Action.ACCESS);
    }

    @RequireStudent
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LessonProgressResponse markCompleted(long lessonId) {
        return update(lessonId, Action.COMPLETE);
    }

    @RequireStudent
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LessonProgressResponse markIncomplete(long lessonId) {
        return update(lessonId, Action.INCOMPLETE);
    }

    private LessonProgressResponse update(long lessonId, Action action) {
        long studentId = access.requireStudentId();
        positive(lessonId, "lessonId");
        // Resolve only the ID before waiting. The enrollment lock also protects first visits.
        long courseId = progress.findVisibleCourseId(studentId, lessonId)
                .orElseThrow(ProgressResourceNotFoundException::new);
        var course = courses.lockForProgress(courseId).orElseThrow(ProgressResourceNotFoundException::new);
        var enrollment = enrollments.lockForProgress(studentId, courseId)
                .orElseThrow(ProgressResourceNotFoundException::new);
        var lesson = lessons.findByIdAndCourse_Id(lessonId, courseId)
                .orElseThrow(ProgressResourceNotFoundException::new);
        access.requireLessonWrite(course, enrollment, lessonId, lesson);

        var existing = progress.lockProgress(studentId, courseId, lessonId);
        if (existing.isEmpty()) {
            if (action != Action.INCOMPLETE) {
                var created = new LessonProgress(enrollment.getStudent(), lesson);
                if (action == Action.COMPLETE) {
                    created.markCompleted();
                }
                progress.saveAndFlush(created);
            }
        } else {
            LessonProgress row = existing.get();
            if (action == Action.ACCESS) {
                row.recordAccess();
                progress.flush();
            } else if (row.isCompleted() != (action == Action.COMPLETE)) {
                if (action == Action.COMPLETE) {
                    row.markCompleted();
                } else {
                    row.markIncomplete();
                }
                progress.flush();
            }
        }
        // Read the persisted timestamp precision and the virtual NOT_STARTED state.
        return lessonResponse(studentId, lessonId);
    }

    @RequireStudent
    public LessonProgressResponse getLessonProgress(long lessonId) {
        long studentId = access.requireStudentId();
        positive(lessonId, "lessonId");
        return lessonResponse(studentId, lessonId);
    }

    private LessonProgressResponse lessonResponse(long studentId, long lessonId) {
        return mapper.toLessonResponse(progress.findVisibleLesson(studentId, lessonId)
                .orElseThrow(ProgressResourceNotFoundException::new));
    }

    private CourseRow summary(long studentId, long courseId) {
        positive(courseId, "courseId");
        return progress.findCourseSummary(studentId, courseId).orElseThrow(ProgressResourceNotFoundException::new);
    }

    private CourseProgressResponse courseResponse(CourseRow row) {
        return mapper.toCourseResponse(row, LessonProgressCalculation.from(row).percentage());
    }

    private StudentProgressResponse studentResponse(StudentRow row) {
        return mapper.toStudentResponse(row, LessonProgressCalculation.from(row).percentage());
    }

    @RequireStudent
    public CourseProgressResponse getCourseProgress(long courseId) {
        return courseResponse(summary(access.requireStudentId(), courseId));
    }

    @RequireStudent
    public PageResponse<LessonProgressResponse> getLessonBreakdown(long courseId, String filter,
            Integer page, Integer size) {
        long studentId = access.requireStudentId();
        var pageable = pageRequest(LESSONS, page, size, null, null);
        var selected = state(filter);
        // A hidden course must not be indistinguishable from an eligible empty page.
        summary(studentId, courseId);
        return PageResponse.from(progress.findBreakdown(studentId, courseId,
                selected == null ? null : selected.name(), pageable).map(mapper::toLessonResponse));
    }

    @RequireStudent
    public ResumeResponse resumeLearning(long courseId) {
        long studentId = access.requireStudentId();
        var course = summary(studentId, courseId);
        return resume.decide(course, progress.findResumeCandidate(studentId, courseId));
    }

    @RequireStudent
    public PageResponse<CourseProgressResponse> getMyProgress(String status, Integer page, Integer size,
            String sortBy, String direction) {
        long studentId = access.requireStudentId();
        var pageable = pageRequest(MY, page, size, sortBy, direction);
        return PageResponse.from(progress.findMyProgress(studentId, enrollmentStatus(status), pageable)
                .map(this::courseResponse));
    }

    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public PageResponse<StudentProgressResponse> getCourseStudents(long courseId, String status,
            Integer page, Integer size, String sortBy, String direction) {
        var viewer = access.requireReportViewer();
        positive(courseId, "courseId");
        var pageable = pageRequest(STUDENTS, page, size, sortBy, direction);
        var selected = enrollmentStatus(status);
        access.requireCourseReport(courses.findById(courseId).orElseThrow(ProgressResourceNotFoundException::new));
        var rows = viewer.getRoles().contains(RoleName.ADMIN)
                ? progress.findAdminProgress(null, courseId, null, selected, pageable)
                : progress.findInstructorProgress(viewer.getId(), courseId, selected, pageable);
        return PageResponse.from(rows.map(this::studentResponse));
    }

    @RequireAdmin
    public PageResponse<StudentProgressResponse> getAdminProgress(Long studentId, Long courseId,
            Long instructorId, String status, Integer page, Integer size, String sortBy, String direction) {
        access.requireAdmin();
        positive(studentId, "studentId");
        positive(courseId, "courseId");
        positive(instructorId, "instructorId");
        var pageable = pageRequest(ADMIN, page, size, sortBy, direction);
        return PageResponse.from(progress.findAdminProgress(studentId, courseId, instructorId,
                enrollmentStatus(status), pageable).map(this::studentResponse));
    }

    private static void positive(Long id, String field) {
        if (id != null && id <= 0) {
            throw new RequestValidationException(List.of(
                    new FieldValidationError(field, "Identifier must be positive")));
        }
    }
}
