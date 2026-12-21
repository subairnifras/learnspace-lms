package com.learnspace.lms.service;

import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.course.CourseResponse;
import com.learnspace.lms.dto.course.CourseSummaryResponse;
import com.learnspace.lms.dto.course.CreateCourseRequest;
import com.learnspace.lms.dto.course.UpdateCourseRequest;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.exception.DuplicateCourseCodeException;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.exception.ResourceConflictException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.mapper.CourseMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.LessonRepository;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.security.authorization.RequireAdmin;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.security.authorization.RequireStudent;
import com.learnspace.lms.validation.RequestDtoValidator;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;

@Service
@Transactional(readOnly = true)
public class CourseService {

    private static final Set<String> COURSE_REFERENCES = Set.of(
            "fk_modules_course", "fk_enrollments_course",
            "fk_assignments_course", "fk_study_plans_course");

    private final CourseRepository courses;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final LessonRepository lessons;
    private final CourseAccessService access;
    private final RequestDtoValidator validator;
    private final CourseMapper mapper;

    public CourseService(CourseRepository courses, UserRepository users,
                         EnrollmentRepository enrollments, LessonRepository lessons,
                         CourseAccessService access, RequestDtoValidator validator,
                         CourseMapper mapper) {
        this.courses = courses;
        this.users = users;
        this.enrollments = enrollments;
        this.lessons = lessons;
        this.access = access;
        this.validator = validator;
        this.mapper = mapper;
    }

    @RequireInstructor
    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request) {
        long owner = access.requireInstructorId();
        validator.validate(request);
        User instructor = users.findById(owner).orElseThrow(ResourceNotFoundException::new);
        checkCode(request.courseCode(), null);
        Course course = new Course(instructor, request.courseCode(), request.title());
        course.setDescription(request.description());
        course.setThumbnailUrl(request.thumbnailUrl());
        return save(course);
    }

    public CourseResponse getCourse(Long courseId) {
        access.requireCatalogAccess();
        Course course = courses.findById(positiveId(courseId, "courseId"))
                .orElseThrow(ResourceNotFoundException::new);
        access.requireCourseRead(course);
        return mapper.toResponse(course);
    }

    @RequireInstructor
    @Transactional
    public CourseResponse updateCourse(Long courseId, UpdateCourseRequest request) {
        Course course = lockWritable(courseId);
        validator.validate(request);
        if (request.courseCode().present() && !course.getCourseCode().equals(request.courseCode().value())) {
            checkCode(request.courseCode().value(), courseId);
            course.setCourseCode(request.courseCode().value());
        }
        if (request.title().present()) {
            course.setTitle(request.title().value());
        }
        if (request.description().present()) {
            course.setDescription(request.description().value());
        }
        if (request.thumbnailUrl().present()) {
            course.setThumbnailUrl(request.thumbnailUrl().value());
        }
        return save(course);
    }

    @RequireInstructor
    @Transactional
    public CourseResponse publishCourse(Long courseId) {
        Course course = lockWritable(courseId);
        if (course.getStatus() != DRAFT || lessons.countByCourse_IdAndPublishedTrue(courseId) == 0) {
            throw new InvalidResourceStateException();
        }
        course.setStatus(PUBLISHED);
        return save(course);
    }

    @RequireInstructor
    @Transactional
    public CourseResponse archiveCourse(Long courseId) {
        Course course = lockWritable(courseId);
        if (course.getStatus() != PUBLISHED) {
            throw new InvalidResourceStateException();
        }
        course.setStatus(ARCHIVED);
        return save(course);
    }

    @RequireInstructor
    @Transactional
    public void deleteCourse(Long courseId) {
        Course course = lockWritable(courseId);
        if (course.getStatus() != DRAFT) {
            throw new InvalidResourceStateException();
        }
        if (courses.hasDeletionDependencies(courseId)) {
            throw new ResourceConflictException();
        }
        try {
            courses.delete(course);
            courses.flush();
        } catch (DataIntegrityViolationException ex) {
            if (matchesConstraint(ex, "23503", COURSE_REFERENCES)) {
                throw new ResourceConflictException(ex);
            }
            throw ex;
        }
    }

    private Course lockWritable(Long courseId) {
        long owner = access.requireInstructorId();
        Course course = courses.lockOwnedCourse(positiveId(courseId, "courseId"), owner)
                .orElseThrow(ResourceNotFoundException::new);
        access.requireWritableCourse(course);
        return course;
    }

    private void checkCode(String code, Long excludedId) {
        if (courses.hasCodeConflict(code, excludedId)) {
            throw new DuplicateCourseCodeException();
        }
    }

    private CourseResponse save(Course course) {
        // Flush before mapping so updates include the @PreUpdate timestamp.
        try {
            return mapper.toResponse(courses.saveAndFlush(course));
        } catch (DataIntegrityViolationException ex) {
            if (matchesConstraint(ex, "23505", Set.of("uk_courses_course_code"))) {
                throw new DuplicateCourseCodeException(ex);
            }
            throw ex;
        }
    }

    private static boolean matchesConstraint(Throwable error, String state, Set<String> names) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                return state.equals(violation.getSQLState()) && violation.getConstraintName() != null
                        && names.contains(violation.getConstraintName());
            }
        }
        return false;
    }

    private static long positiveId(Long id, String field) {
        if (id == null || id <= 0) {
            throw new RequestValidationException(List.of(
                    new FieldValidationError(field, "Identifier must be positive")));
        }
        return id;
    }

    public PageResponse<CourseSummaryResponse> getCatalog(
            String search, Integer page, Integer size, String sortBy, String direction) {
        access.requireCatalogAccess();
        return list(null, PUBLISHED, search, CourseQueryPolicy.courses(page, size, sortBy, direction));
    }

    @RequireInstructor
    public PageResponse<CourseSummaryResponse> getMyCourses(
            CourseStatus status, String search, Integer page, Integer size, String sortBy, String direction) {
        return list(access.requireInstructorId(), status, search,
                CourseQueryPolicy.courses(page, size, sortBy, direction));
    }

    @RequireAdmin
    public PageResponse<CourseSummaryResponse> getAdminCourses(
            Long instructorId, CourseStatus status, String search,
            Integer page, Integer size, String sortBy, String direction) {
        access.requireAdmin();
        if (instructorId != null) {
            positiveId(instructorId, "instructorId");
        }
        return list(instructorId, status, search, CourseQueryPolicy.courses(page, size, sortBy, direction));
    }

    private PageResponse<CourseSummaryResponse> list(
            Long instructor, CourseStatus status, String search, Pageable page) {
        boolean filtered = search != null && !search.isBlank();
        Page<Course> result;
        if (instructor != null && status != null) {
            result = filtered
                    ? courses.findAllByInstructor_IdAndStatusAndTitleContainingIgnoreCase(
                            instructor, status, search.strip(), page)
                    : courses.findAllByInstructor_IdAndStatus(instructor, status, page);
        } else if (instructor != null) {
            result = filtered
                    ? courses.findAllByInstructor_IdAndTitleContainingIgnoreCase(instructor, search.strip(), page)
                    : courses.findAllByInstructor_Id(instructor, page);
        } else if (status != null) {
            result = filtered
                    ? courses.findAllByStatusAndTitleContainingIgnoreCase(status, search.strip(), page)
                    : courses.findAllByStatus(status, page);
        } else {
            result = filtered
                    ? courses.findAllByTitleContainingIgnoreCase(search.strip(), page)
                    : courses.findAll(page);
        }
        return PageResponse.from(result.map(mapper::toSummaryResponse));
    }

    @RequireStudent
    public PageResponse<CourseSummaryResponse> getEnrolledCourses(
            EnrollmentStatus status, String search, Integer page, Integer size, String sortBy, String direction) {
        long student = access.requireStudentId();
        var eligible = CourseQueryPolicy.enrollmentStatuses(status);
        var states = CourseAccessService.LEARNING_STATUSES;
        var pageable = CourseQueryPolicy.enrolled(page, size, sortBy, direction);
        Page<Enrollment> result = search == null || search.isBlank()
                ? enrollments.findAllByStudent_IdAndStatusInAndCourse_StatusIn(student, eligible, states, pageable)
                : enrollments.findAllByStudent_IdAndStatusInAndCourse_StatusInAndCourse_TitleContainingIgnoreCase(
                        student, eligible, states, search.strip(), pageable);
        return PageResponse.from(result.map(e -> mapper.toSummaryResponse(e.getCourse())));
    }
}
