package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CourseManagementRepositoryIntegrationTest
        extends AbstractRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private LessonRepository lessonRepository;

    // Test fixture helpers

    private User createInstructor() {

        User instructor = userRepository.saveAndFlush(
                new User(
                        "Integration",
                        "Instructor",
                        "instructor-" + UUID.randomUUID()
                                + "@example.test",
                        "test-password-hash"
                )
        );

        Role instructorRole = roleRepository
                .findByName(RoleName.INSTRUCTOR)
                .orElseThrow();

        userRoleRepository.saveAndFlush(
                new UserRole(instructor, instructorRole)
        );

        return instructor;
    }

    private Course createCourse(User instructor) {

        return courseRepository.saveAndFlush(
                new Course(
                        instructor,
                        "IT-" + UUID.randomUUID(),
                        "Integration Test Course"
                )
        );
    }

    private Module createModule(
            Course course,
            String title,
            int sortOrder
    ) {

        return moduleRepository.saveAndFlush(
                new Module(course, title, sortOrder)
        );
    }

    private Lesson createLesson(
            Module module,
            String title,
            int sortOrder,
            boolean published
    ) {

        Lesson lesson = new Lesson(
                module,
                title,
                sortOrder
        );

        lesson.setPublished(published);

        return lessonRepository.saveAndFlush(lesson);
    }

    // IT015
    @Test
    void shouldCreateAndRetrieveCourse() {

        User instructor = createInstructor();

        Course course = createCourse(instructor);

        Long courseId = course.getId();
        Long instructorId = instructor.getId();

        flushAndClear();

        Course retrieved = courseRepository
                .findById(courseId)
                .orElseThrow();

        assertEquals(
                "Integration Test Course",
                retrieved.getTitle()
        );

        assertEquals(
                instructorId,
                retrieved.getInstructor().getId()
        );

        assertEquals(
                CourseStatus.DRAFT,
                retrieved.getStatus()
        );

        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }

    // IT016
    @Test
    void shouldFindCourseByCode() {

        Course course = createCourse(createInstructor());

        String courseCode = course.getCourseCode();
        Long courseId = course.getId();

        flushAndClear();

        assertTrue(
                courseRepository.existsByCourseCode(courseCode)
        );

        Course retrieved = courseRepository
                .findByCourseCode(courseCode)
                .orElseThrow();

        assertEquals(courseId, retrieved.getId());
    }

    // IT017
    @Test
    void shouldUpdateCourseInformation() {

        Course course = createCourse(createInstructor());

        Long courseId = course.getId();

        course.setTitle("Updated Course Title");
        course.setDescription("Updated course description");
        course.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(course);

        flushAndClear();

        Course retrieved = courseRepository
                .findById(courseId)
                .orElseThrow();

        assertEquals(
                "Updated Course Title",
                retrieved.getTitle()
        );

        assertEquals(
                "Updated course description",
                retrieved.getDescription()
        );

        assertEquals(
                CourseStatus.PUBLISHED,
                retrieved.getStatus()
        );
    }

    // IT018
    @Test
    void shouldFilterCoursesByInstructorAndStatus() {

        User instructor = createInstructor();

        Course draftCourse = createCourse(instructor);

        Course publishedCourse = createCourse(instructor);

        publishedCourse.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(publishedCourse);

        Long instructorId = instructor.getId();
        Long draftId = draftCourse.getId();
        Long publishedId = publishedCourse.getId();

        flushAndClear();

        assertEquals(
                2L,
                courseRepository.countByInstructor_Id(
                        instructorId
                )
        );

        List<Course> publishedCourses = courseRepository
                .findAllByInstructor_IdAndStatus(
                        instructorId,
                        CourseStatus.PUBLISHED
                );

        assertEquals(1, publishedCourses.size());

        assertEquals(
                publishedId,
                publishedCourses.getFirst().getId()
        );

        List<Course> draftCourses = courseRepository
                .findAllByInstructor_IdAndStatus(
                        instructorId,
                        CourseStatus.DRAFT
                );

        assertEquals(1, draftCourses.size());

        assertEquals(
                draftId,
                draftCourses.getFirst().getId()
        );

        assertEquals(
                2,
                courseRepository
                        .findAllByInstructor_Id(instructorId)
                        .size()
        );
    }

    // IT019
    @Test
    void shouldSearchPublishedCoursesByTitle() {

        Course course = createCourse(createInstructor());

        String uniqueTitle = "Java-" + UUID.randomUUID();

        course.setTitle(uniqueTitle);
        course.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(course);

        Long courseId = course.getId();

        flushAndClear();

        List<Course> results = courseRepository
                .findAllByStatusAndTitleContainingIgnoreCase(
                        CourseStatus.PUBLISHED,
                        uniqueTitle.toUpperCase(
                                java.util.Locale.ROOT
                        )
                );

        assertEquals(1, results.size());

        assertEquals(
                courseId,
                results.getFirst().getId()
        );
    }

    // IT020
    @Test
    void shouldCreateAndRetrieveModule() {

        Course course = createCourse(createInstructor());

        Module module = createModule(
                course,
                "Introduction",
                1
        );

        Long moduleId = module.getId();
        Long courseId = course.getId();

        flushAndClear();

        Module retrieved = moduleRepository
                .findByIdAndCourse_Id(moduleId, courseId)
                .orElseThrow();

        assertEquals("Introduction", retrieved.getTitle());

        assertEquals(1, retrieved.getSortOrder());

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertNotNull(retrieved.getCreatedAt());
    }

    // IT021
    @Test
    void shouldRetrieveModulesInCorrectOrder() {

        Course course = createCourse(createInstructor());

        createModule(course, "Module Three", 3);
        createModule(course, "Module One", 1);
        createModule(course, "Module Two", 2);

        Long courseId = course.getId();

        flushAndClear();

        List<Module> modules = moduleRepository
                .findAllByCourse_IdOrderBySortOrderAsc(
                        courseId
                );

        assertEquals(3, modules.size());

        assertEquals(1, modules.get(0).getSortOrder());
        assertEquals(2, modules.get(1).getSortOrder());
        assertEquals(3, modules.get(2).getSortOrder());

        assertEquals(
                3L,
                moduleRepository.countByCourse_Id(courseId)
        );

        assertTrue(
                moduleRepository
                        .existsByCourse_IdAndSortOrder(
                                courseId,
                                2
                        )
        );

        assertEquals(
                "Module Two",
                moduleRepository
                        .findByCourse_IdAndSortOrder(
                                courseId,
                                2
                        )
                        .orElseThrow()
                        .getTitle()
        );
    }

    // IT022
    @Test
    void shouldCreateLessonWithCorrectCourseRelationship() {

        Course course = createCourse(createInstructor());

        Module module = createModule(
                course,
                "Introduction",
                1
        );

        Lesson lesson = createLesson(
                module,
                "First Lesson",
                1,
                false
        );

        Long lessonId = lesson.getId();
        Long moduleId = module.getId();
        Long courseId = course.getId();

        flushAndClear();

        Lesson retrieved = lessonRepository
                .findByIdAndCourse_Id(lessonId, courseId)
                .orElseThrow();

        assertEquals("First Lesson", retrieved.getTitle());

        assertEquals(
                moduleId,
                retrieved.getModule().getId()
        );

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertFalse(retrieved.isPublished());

        assertEquals(0, retrieved.getDurationMinutes());

        assertTrue(
                lessonRepository
                        .findByIdAndModule_Id(
                                lessonId,
                                moduleId
                        )
                        .isPresent()
        );
    }

    // IT023
    @Test
    void shouldUpdateLessonInformation() {

        Course course = createCourse(createInstructor());

        Module module = createModule(course, "Module One", 1);

        Lesson lesson = createLesson(
                module,
                "Original Lesson",
                1,
                false
        );

        Long lessonId = lesson.getId();

        lesson.setTitle("Updated Lesson");
        lesson.setContent("Updated lesson content");
        lesson.setDurationMinutes(45);
        lesson.setPublished(true);

        lessonRepository.saveAndFlush(lesson);

        flushAndClear();

        Lesson retrieved = lessonRepository
                .findById(lessonId)
                .orElseThrow();

        assertEquals("Updated Lesson", retrieved.getTitle());

        assertEquals(
                "Updated lesson content",
                retrieved.getContent()
        );

        assertEquals(45, retrieved.getDurationMinutes());

        assertTrue(retrieved.isPublished());
    }

    // IT024
    @Test
    void shouldRetrieveLessonsInModuleOrder() {

        Course course = createCourse(createInstructor());

        Module module = createModule(course, "Module One", 1);

        createLesson(module, "Lesson Three", 3, true);
        createLesson(module, "Lesson One", 1, true);
        createLesson(module, "Lesson Two", 2, false);

        Long moduleId = module.getId();

        flushAndClear();

        List<Lesson> lessons = lessonRepository
                .findAllByModule_IdOrderBySortOrderAsc(
                        moduleId
                );

        assertEquals(3, lessons.size());

        assertEquals(1, lessons.get(0).getSortOrder());
        assertEquals(2, lessons.get(1).getSortOrder());
        assertEquals(3, lessons.get(2).getSortOrder());

        assertEquals(
                3L,
                lessonRepository.countByModule_Id(moduleId)
        );

        assertTrue(
                lessonRepository
                        .existsByModule_IdAndSortOrder(
                                moduleId,
                                2
                        )
        );

        assertEquals(
                2,
                lessonRepository
                        .findAllByModule_IdAndPublishedTrueOrderBySortOrderAsc(
                                moduleId
                        )
                        .size()
        );
    }

    // IT025
    @Test
    void shouldRetrievePublishedLessonsAcrossCourse() {

        Course course = createCourse(createInstructor());

        Module moduleTwo = createModule(
                course,
                "Module Two",
                2
        );

        Module moduleOne = createModule(
                course,
                "Module One",
                1
        );

        createLesson(moduleTwo, "M2 Lesson One", 1, true);

        createLesson(moduleOne, "M1 Lesson Two", 2, false);

        createLesson(moduleOne, "M1 Lesson One", 1, true);

        createLesson(moduleOne, "M1 Lesson Three", 3, true);

        Long courseId = course.getId();

        flushAndClear();

        List<Lesson> publishedLessons = lessonRepository
                .findAllByCourse_IdAndPublishedTrueOrderByModule_SortOrderAscSortOrderAsc(
                        courseId
                );

        assertEquals(3, publishedLessons.size());

        assertEquals(
                "M1 Lesson One",
                publishedLessons.get(0).getTitle()
        );

        assertEquals(
                "M1 Lesson Three",
                publishedLessons.get(1).getTitle()
        );

        assertEquals(
                "M2 Lesson One",
                publishedLessons.get(2).getTitle()
        );

        assertEquals(
                4L,
                lessonRepository.countByCourse_Id(courseId)
        );

        assertEquals(
                3L,
                lessonRepository
                        .countByCourse_IdAndPublishedTrue(
                                courseId
                        )
        );

        assertEquals(
                4,
                lessonRepository
                        .findAllByCourse_IdOrderByModule_SortOrderAscSortOrderAsc(
                                courseId
                        )
                        .size()
        );
    }

    // IT026
    @Test
    void shouldDeleteCourseInDependencySafeOrder() {

        Course course = createCourse(createInstructor());

        Module module = createModule(
                course,
                "Module One",
                1
        );

        Lesson lesson = createLesson(
                module,
                "Lesson One",
                1,
                false
        );

        Long courseId = course.getId();
        Long moduleId = module.getId();
        Long lessonId = lesson.getId();

        lessonRepository.delete(lesson);
        lessonRepository.flush();

        moduleRepository.delete(module);
        moduleRepository.flush();

        courseRepository.delete(course);

        flushAndClear();

        assertFalse(lessonRepository.existsById(lessonId));

        assertFalse(moduleRepository.existsById(moduleId));

        assertFalse(courseRepository.existsById(courseId));
    }
}