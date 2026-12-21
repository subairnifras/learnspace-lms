package com.learnspace.lms.service;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.dto.module.CreateModuleRequest;
import com.learnspace.lms.dto.module.ModuleResponse;
import com.learnspace.lms.dto.module.UpdateModuleRequest;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.exception.ResourceConflictException;
import com.learnspace.lms.exception.ResourceNotFoundException;
import com.learnspace.lms.mapper.ModuleMapper;
import com.learnspace.lms.repository.CourseRepository;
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
public class ModuleService {

    private static final Set<String> LESSON_REFERENCES =
            Set.of("fk_lessons_module", "fk_lessons_module_course");

    private final CourseRepository courses;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final CourseAccessService access;
    private final RequestDtoValidator validator;
    private final ModuleMapper mapper;

    public ModuleService(CourseRepository courses, ModuleRepository modules,
                         LessonRepository lessons, CourseAccessService access,
                         RequestDtoValidator validator, ModuleMapper mapper) {
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.access = access;
        this.validator = validator;
        this.mapper = mapper;
    }

    public List<ModuleResponse> getModules(Long courseId) {
        List<Module> result = visibility(courseId) == PUBLISHED_ONLY
                ? modules.findStudentModules(courseId)
                : modules.findAllByCourse_IdOrderBySortOrderAsc(courseId);
        return result.stream().map(mapper::toResponse).toList();
    }

    public ModuleResponse getModule(Long courseId, Long moduleId) {
        validateId(moduleId, "moduleId");
        var result = visibility(courseId) == PUBLISHED_ONLY
                ? modules.findStudentModule(courseId, moduleId)
                : modules.findByIdAndCourse_Id(moduleId, courseId);
        return mapper.toResponse(result.orElseThrow(ResourceNotFoundException::new));
    }

    @RequireInstructor
    @Transactional
    public ModuleResponse createModule(Long courseId, CreateModuleRequest request) {
        Course course = lockWritableCourse(courseId);
        validator.validate(request);
        if (modules.existsByCourse_IdAndSortOrder(courseId, request.sortOrder())) {
            throw new ResourceConflictException();
        }
        Module module = new Module(course, request.title(), request.sortOrder());
        module.setDescription(request.description());
        return save(module);
    }

    @RequireInstructor
    @Transactional
    public ModuleResponse updateModule(Long courseId, Long moduleId, UpdateModuleRequest request) {
        Module module = writableModule(courseId, moduleId);
        validator.validate(request);
        if (request.sortOrder().present() && request.sortOrder().value() != module.getSortOrder()) {
            int order = request.sortOrder().value();
            if (modules.existsByCourse_IdAndSortOrderAndIdNot(courseId, order, moduleId)) {
                throw new ResourceConflictException();
            }
            module.setSortOrder(order);
        }
        if (request.title().present()) {
            module.setTitle(request.title().value());
        }
        if (request.description().present()) {
            module.setDescription(request.description().value());
        }
        return save(module);
    }

    @RequireInstructor
    @Transactional
    public void deleteModule(Long courseId, Long moduleId) {
        Module module = writableModule(courseId, moduleId);
        // Never cascade into lessons, including unpublished lessons with academic history.
        if (lessons.countByModule_Id(moduleId) > 0) {
            throw new ResourceConflictException();
        }
        try {
            modules.delete(module);
            modules.flush();
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, "23503", LESSON_REFERENCES);
        }
    }

    private CourseAccessService.LessonVisibility visibility(Long courseId) {
        access.requireCatalogAccess();
        validateId(courseId, "courseId");
        Course course = courses.findById(courseId).orElseThrow(ResourceNotFoundException::new);
        return access.requireLearningAccess(course);
    }

    // Take the same parent lock as CourseService before reading any mutable child state.
    private Course lockWritableCourse(Long courseId) {
        long owner = access.requireInstructorId();
        validateId(courseId, "courseId");
        Course course = courses.lockOwnedCourse(courseId, owner)
                .orElseThrow(ResourceNotFoundException::new);
        access.requireWritableCourse(course);
        return course;
    }

    private Module writableModule(Long courseId, Long moduleId) {
        validateId(moduleId, "moduleId");
        lockWritableCourse(courseId);
        return modules.findByIdAndCourse_Id(moduleId, courseId)
                .orElseThrow(ResourceNotFoundException::new);
    }

    private ModuleResponse save(Module module) {
        try {
            return mapper.toResponse(modules.saveAndFlush(module));
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex, "23505", Set.of("uk_modules_course_sort_order"));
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
