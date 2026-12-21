package com.learnspace.lms.service;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.dto.lesson.CreateLessonRequest;
import com.learnspace.lms.dto.lesson.LessonResponse;
import com.learnspace.lms.dto.lesson.LessonSummaryResponse;
import com.learnspace.lms.dto.lesson.UpdateLessonRequest;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.exception.ResourceConflictException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.mapper.LessonMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.LessonProgressRepository;
import com.learnspace.lms.repository.LessonRepository;
import com.learnspace.lms.repository.ModuleRepository;
import com.learnspace.lms.security.authorization.RequireInstructor;
import com.learnspace.lms.validation.RequestDtoValidator;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static com.learnspace.lms.service.CourseAccessService.LessonVisibility.PUBLISHED_ONLY;

@Service
@Transactional(readOnly = true)
public class LessonService {

    private static final Set<String> PROGRESS_REFERENCES =
            Set.of("fk_lesson_progress_lesson", "fk_lesson_progress_lesson_course");

    private final CourseRepository courses;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final LessonProgressRepository progress;
    private final CourseAccessService access;
    private final RequestDtoValidator validator;
    private final LessonMapper mapper;

    public LessonService(CourseRepository courses, ModuleRepository modules,
                         LessonRepository lessons, LessonProgressRepository progress,
                         CourseAccessService access, RequestDtoValidator validator,
                         LessonMapper mapper) {
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.progress = progress;
        this.access = access;
        this.validator = validator;
        this.mapper = mapper;
    }

    public List<LessonSummaryResponse> getLessons(Long courseId, Long moduleId) {
        boolean publishedOnly = publishedOnly(courseId, moduleId);
        List<Lesson> result = publishedOnly
                ? lessons.findAllByModule_IdAndPublishedTrueOrderBySortOrderAsc(moduleId)
                : lessons.findAllByModule_IdOrderBySortOrderAsc(moduleId);
        return result.stream().map(mapper::toSummaryResponse).toList();
    }

    public LessonResponse getLesson(Long courseId, Long moduleId, Long lessonId) {
        validateId(lessonId, "lessonId");
        var result = publishedOnly(courseId, moduleId)
                ? lessons.findByIdAndModule_IdAndCourse_IdAndPublishedTrue(lessonId, moduleId, courseId)
                : lessons.findByIdAndModule_IdAndCourse_Id(lessonId, moduleId, courseId);
        return mapper.toResponse(result.orElseThrow(ResourceNotFoundException::new));
    }

    private boolean publishedOnly(Long courseId, Long moduleId) {
        access.requireCatalogAccess();
        validateId(courseId, "courseId");
        validateId(moduleId, "moduleId");
        Course course = courses.findById(courseId).orElseThrow(ResourceNotFoundException::new);
        boolean restricted = access.requireLearningAccess(course) == PUBLISHED_ONLY;
        var module = restricted ? modules.findStudentModule(courseId, moduleId)
                : modules.findByIdAndCourse_Id(moduleId, courseId);
        module.orElseThrow(ResourceNotFoundException::new);
        return restricted;
    }

    @RequireInstructor
    @Transactional
    public LessonResponse createLesson(Long courseId, Long moduleId, CreateLessonRequest request) {
        Module module = lockParent(courseId, moduleId);
        validator.validate(request);
        if (lessons.existsByModule_IdAndSortOrder(moduleId, request.sortOrder())) {
            throw new ResourceConflictException();
        }
        Lesson lesson = new Lesson(module, request.title(), request.sortOrder());
        lesson.setContent(request.content());
        lesson.setVideoUrl(request.videoUrl());
        lesson.setResourceUrl(request.resourceUrl());
        lesson.setDurationMinutes(request.durationMinutes());
        return save(lesson);
    }

    @RequireInstructor
    @Transactional
    public LessonResponse updateLesson(Long courseId, Long moduleId, Long lessonId,
                                       UpdateLessonRequest request) {
        Lesson lesson = writableLesson(courseId, moduleId, lessonId);
        validator.validate(request);
        if (request.sortOrder().present() && request.sortOrder().value() != lesson.getSortOrder()) {
            int order = request.sortOrder().value();
            if (lessons.existsByModule_IdAndSortOrderAndIdNot(moduleId, order, lessonId)) {
                throw new ResourceConflictException();
            }
            lesson.setSortOrder(order);
        }
        if (request.title().present()) {
            lesson.setTitle(request.title().value());
        }
        if (request.content().present()) {
            lesson.setContent(request.content().value());
        }
        if (request.videoUrl().present()) {
            lesson.setVideoUrl(request.videoUrl().value());
        }
        if (request.resourceUrl().present()) {
            lesson.setResourceUrl(request.resourceUrl().value());
        }
        if (request.durationMinutes().present()) {
            lesson.setDurationMinutes(request.durationMinutes().value());
        }
        return save(lesson);
    }

    @RequireInstructor
    @Transactional
    public LessonResponse publishLesson(Long courseId, Long moduleId, Long lessonId) {
        Lesson lesson = writableLesson(courseId, moduleId, lessonId);
        if (lesson.isPublished()) {
            throw new InvalidResourceStateException();
        }
        lesson.setPublished(true);
        return save(lesson);
    }

    @RequireInstructor
    @Transactional
    public LessonResponse unpublishLesson(Long courseId, Long moduleId, Long lessonId) {
        Lesson lesson = writableLesson(courseId, moduleId, lessonId);
        if (!lesson.isPublished()) {
            throw new InvalidResourceStateException();
        }
        protectFinalLesson(lesson);
        lesson.setPublished(false);
        return save(lesson);
    }

    @RequireInstructor
    @Transactional
    public void deleteLesson(Long courseId, Long moduleId, Long lessonId) {
        Lesson lesson = writableLesson(courseId, moduleId, lessonId);
        protectFinalLesson(lesson);
        if (progress.existsByLesson_Id(lessonId)) {
            throw new ResourceConflictException();
        }
        try {
            lessons.delete(lesson);
            lessons.flush();
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, "23503", PROGRESS_REFERENCES);
        }
    }

    // Serialize all lesson writes against course publication, archival and module changes.
    private Module lockParent(Long courseId, Long moduleId) {
        long owner = access.requireInstructorId();
        validateId(courseId, "courseId");
        validateId(moduleId, "moduleId");
        Course course = courses.lockOwnedCourse(courseId, owner)
                .orElseThrow(ResourceNotFoundException::new);
        access.requireWritableCourse(course);
        return modules.findByIdAndCourse_Id(moduleId, courseId)
                .orElseThrow(ResourceNotFoundException::new);
    }

    private Lesson writableLesson(Long courseId, Long moduleId, Long lessonId) {
        validateId(lessonId, "lessonId");
        lockParent(courseId, moduleId);
        return lessons.findByIdAndModule_IdAndCourse_Id(lessonId, moduleId, courseId)
                .orElseThrow(ResourceNotFoundException::new);
    }

    private void protectFinalLesson(Lesson lesson) {
        Course course = lesson.getCourse();
        if (lesson.isPublished() && course.getStatus() == CourseStatus.PUBLISHED
                && lessons.countByCourse_IdAndPublishedTrue(course.getId()) <= 1) {
            throw new InvalidResourceStateException();
        }
    }

    private LessonResponse save(Lesson lesson) {
        try {
            return mapper.toResponse(lessons.saveAndFlush(lesson));
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, "23505", Set.of("uk_lessons_module_sort_order"));
        }
    }

    private static RuntimeException translate(DataIntegrityViolationException ex,
                                              String state, Set<String> constraints) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && state.equals(violation.getSQLState())
                    && violation.getConstraintName() != null
                    && constraints.contains(violation.getConstraintName())) {
                return new ResourceConflictException(ex);
            }
        }
        return ex;
    }

    private static void validateId(Long id, String field) {
        if (id == null || id <= 0) {
            throw new RequestValidationException(List.of(
                    new FieldValidationError(field, "Identifier must be positive")));
        }
    }
}
