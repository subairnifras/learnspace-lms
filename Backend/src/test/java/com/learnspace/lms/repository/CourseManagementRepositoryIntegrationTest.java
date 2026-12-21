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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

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

    // =========================================================
    // Test fixture helpers
    // =========================================================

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

    // =========================================================
    // Existing integration tests: IT015 - IT026
    // =========================================================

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

    // =========================================================
    // Phase 8: CourseRepository integration tests
    // CM01 - CM09
    // =========================================================

    // CM01
    @Test
    void shouldFindCourseByIdAndInstructor() {

        User owner = createInstructor();
        User otherInstructor = createInstructor();

        Course course = createCourse(owner);

        Long courseId = course.getId();
        Long ownerId = owner.getId();
        Long otherInstructorId = otherInstructor.getId();

        flushAndClear();

        assertEquals(
                courseId,
                courseRepository
                        .findByIdAndInstructor_Id(
                                courseId,
                                ownerId
                        )
                        .orElseThrow()
                        .getId()
        );

        assertTrue(
                courseRepository
                        .findByIdAndInstructor_Id(
                                courseId,
                                otherInstructorId
                        )
                        .isEmpty()
        );
    }

    // CM02
    @Test
    void shouldExcludeCurrentCourseFromDuplicateCodeCheck() {

        User instructor = createInstructor();

        Course first = createCourse(instructor);
        Course second = createCourse(instructor);

        Long firstId = first.getId();
        Long secondId = second.getId();

        String firstCode = first.getCourseCode();

        flushAndClear();

        assertFalse(
                courseRepository.existsByCourseCodeAndIdNot(
                        firstCode,
                        firstId
                )
        );

        assertTrue(
                courseRepository.existsByCourseCodeAndIdNot(
                        firstCode,
                        secondId
                )
        );

        assertFalse(
                courseRepository.existsByCourseCodeAndIdNot(
                        "UNKNOWN-" + UUID.randomUUID(),
                        firstId
                )
        );
    }

    // CM03
    @Test
    void shouldPaginateCoursesByStatus() {

        User instructor = createInstructor();

        long baseline = courseRepository.countByStatus(
                CourseStatus.PUBLISHED
        );

        Course first = createCourse(instructor);
        Course second = createCourse(instructor);

        first.setStatus(CourseStatus.PUBLISHED);
        second.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(first);
        courseRepository.saveAndFlush(second);

        createCourse(instructor);

        Long firstId = first.getId();
        Long secondId = second.getId();

        flushAndClear();

        Page<Course> firstPage = courseRepository
                .findAllByStatus(
                        CourseStatus.PUBLISHED,
                        PageRequest.of(
                                0,
                                1,
                                Sort.by(
                                        Sort.Direction.DESC,
                                        "id"
                                )
                        )
                );

        Page<Course> secondPage = courseRepository
                .findAllByStatus(
                        CourseStatus.PUBLISHED,
                        PageRequest.of(
                                1,
                                1,
                                Sort.by(
                                        Sort.Direction.DESC,
                                        "id"
                                )
                        )
                );

        assertEquals(
                baseline + 2,
                firstPage.getTotalElements()
        );

        assertEquals(1, firstPage.getNumberOfElements());
        assertEquals(1, secondPage.getNumberOfElements());

        assertEquals(
                secondId,
                firstPage.getContent().getFirst().getId()
        );

        assertEquals(
                firstId,
                secondPage.getContent().getFirst().getId()
        );

        assertTrue(firstPage.hasNext());

        assertTrue(
                firstPage.getContent().stream()
                        .allMatch(course ->
                                course.getStatus()
                                        == CourseStatus.PUBLISHED)
        );
    }

    // CM04
    @Test
    void shouldSearchAndPaginatePublishedCourses() {

        User instructor = createInstructor();

        String keyword = "Java-" + UUID.randomUUID();

        Course first = createCourse(instructor);
        first.setTitle(keyword + " Basics");
        first.setStatus(CourseStatus.PUBLISHED);
        courseRepository.saveAndFlush(first);

        Course second = createCourse(instructor);
        second.setTitle(keyword + " Advanced");
        second.setStatus(CourseStatus.PUBLISHED);
        courseRepository.saveAndFlush(second);

        Course draft = createCourse(instructor);
        draft.setTitle(keyword + " Draft");
        courseRepository.saveAndFlush(draft);

        Long firstId = first.getId();
        Long secondId = second.getId();

        flushAndClear();

        String search = keyword.toUpperCase(
                java.util.Locale.ROOT
        );

        Page<Course> firstPage = courseRepository
                .findAllByStatusAndTitleContainingIgnoreCase(
                        CourseStatus.PUBLISHED,
                        search,
                        PageRequest.of(
                                0,
                                1,
                                Sort.by("title").ascending()
                        )
                );

        Page<Course> secondPage = courseRepository
                .findAllByStatusAndTitleContainingIgnoreCase(
                        CourseStatus.PUBLISHED,
                        search,
                        PageRequest.of(
                                1,
                                1,
                                Sort.by("title").ascending()
                        )
                );

        assertEquals(2, firstPage.getTotalElements());
        assertEquals(2, firstPage.getTotalPages());

        assertEquals(
                secondId,
                firstPage.getContent().getFirst().getId()
        );

        assertEquals(
                firstId,
                secondPage.getContent().getFirst().getId()
        );

        assertTrue(secondPage.isLast());
    }

    // CM05
    @Test
    void shouldPaginateOnlyOwnedInstructorCourses() {

        User owner = createInstructor();
        User otherInstructor = createInstructor();

        Course first = createCourse(owner);
        Course second = createCourse(owner);

        createCourse(otherInstructor);

        Long ownerId = owner.getId();
        Long firstId = first.getId();
        Long secondId = second.getId();

        flushAndClear();

        Page<Course> firstPage = courseRepository
                .findAllByInstructor_Id(
                        ownerId,
                        PageRequest.of(
                                0,
                                1,
                                Sort.by("id").ascending()
                        )
                );

        Page<Course> secondPage = courseRepository
                .findAllByInstructor_Id(
                        ownerId,
                        PageRequest.of(
                                1,
                                1,
                                Sort.by("id").ascending()
                        )
                );

        assertEquals(2, firstPage.getTotalElements());
        assertEquals(2, firstPage.getTotalPages());

        assertEquals(
                firstId,
                firstPage.getContent().getFirst().getId()
        );

        assertEquals(
                secondId,
                secondPage.getContent().getFirst().getId()
        );

        assertTrue(secondPage.isLast());
    }

    // CM06
    @Test
    void shouldPaginateInstructorCoursesByStatus() {

        User owner = createInstructor();
        User otherInstructor = createInstructor();

        Course published = createCourse(owner);

        published.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(published);

        createCourse(owner);

        Course otherPublished = createCourse(otherInstructor);

        otherPublished.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(otherPublished);

        Long ownerId = owner.getId();
        Long publishedId = published.getId();

        flushAndClear();

        Page<Course> results = courseRepository
                .findAllByInstructor_IdAndStatus(
                        ownerId,
                        CourseStatus.PUBLISHED,
                        PageRequest.of(0, 20)
                );

        assertEquals(1, results.getTotalElements());

        assertEquals(
                publishedId,
                results.getContent().getFirst().getId()
        );
    }

    // CM07
    @Test
    void shouldSearchOnlyOwnedInstructorCourses() {

        User owner = createInstructor();
        User otherInstructor = createInstructor();

        String keyword = "Spring-" + UUID.randomUUID();

        Course matching = createCourse(owner);

        matching.setTitle(keyword + " Boot");

        courseRepository.saveAndFlush(matching);

        createCourse(owner);

        Course otherCourse = createCourse(otherInstructor);

        otherCourse.setTitle(keyword + " Security");

        courseRepository.saveAndFlush(otherCourse);

        Long ownerId = owner.getId();
        Long matchingId = matching.getId();

        flushAndClear();

        Page<Course> results = courseRepository
                .findAllByInstructor_IdAndTitleContainingIgnoreCase(
                        ownerId,
                        keyword.toUpperCase(
                                java.util.Locale.ROOT
                        ),
                        PageRequest.of(0, 20)
                );

        assertEquals(1, results.getTotalElements());

        assertEquals(
                matchingId,
                results.getContent().getFirst().getId()
        );
    }

    // CM08
    @Test
    void shouldSearchInstructorCoursesByTitleAndStatus() {

        User owner = createInstructor();
        User otherInstructor = createInstructor();

        String keyword = "Database-" + UUID.randomUUID();

        Course matching = createCourse(owner);

        matching.setTitle(keyword + " PostgreSQL");
        matching.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(matching);

        Course draft = createCourse(owner);

        draft.setTitle(keyword + " Draft");

        courseRepository.saveAndFlush(draft);

        Course otherCourse = createCourse(otherInstructor);

        otherCourse.setTitle(keyword + " Advanced");
        otherCourse.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(otherCourse);

        Course unrelated = createCourse(owner);

        unrelated.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(unrelated);

        Long ownerId = owner.getId();
        Long matchingId = matching.getId();

        flushAndClear();

        Page<Course> results = courseRepository
                .findAllByInstructor_IdAndStatusAndTitleContainingIgnoreCase(
                        ownerId,
                        CourseStatus.PUBLISHED,
                        keyword.toUpperCase(
                                java.util.Locale.ROOT
                        ),
                        PageRequest.of(0, 20)
                );

        assertEquals(1, results.getTotalElements());

        assertEquals(
                matchingId,
                results.getContent().getFirst().getId()
        );
    }

    // CM09
    @Test
    void shouldSearchCoursesAcrossInstructorsAndStatuses() {

        User firstInstructor = createInstructor();
        User secondInstructor = createInstructor();

        String keyword = "Admin-" + UUID.randomUUID();

        Course draft = createCourse(firstInstructor);

        draft.setTitle(keyword + " Draft");

        courseRepository.saveAndFlush(draft);

        Course published = createCourse(secondInstructor);

        published.setTitle(keyword + " Published");
        published.setStatus(CourseStatus.PUBLISHED);

        courseRepository.saveAndFlush(published);

        createCourse(firstInstructor);

        Long draftId = draft.getId();
        Long publishedId = published.getId();

        flushAndClear();

        Page<Course> results = courseRepository
                .findAllByTitleContainingIgnoreCase(
                        keyword.toUpperCase(
                                java.util.Locale.ROOT
                        ),
                        PageRequest.of(
                                0,
                                20,
                                Sort.by("id").ascending()
                        )
                );

        assertEquals(2, results.getTotalElements());

        assertEquals(
                List.of(draftId, publishedId),
                results.getContent().stream()
                        .map(Course::getId)
                        .toList()
        );
    }

    // =========================================================
    // Phase 8: ModuleRepository integration test
    // CM10
    // =========================================================

    // CM10
    @Test
    void shouldExcludeCurrentModuleFromSortOrderConflict() {

        Course course = createCourse(createInstructor());

        Module first = createModule(
                course,
                "First Module",
                1
        );

        Module second = createModule(
                course,
                "Second Module",
                2
        );

        Course otherCourse = createCourse(createInstructor());

        createModule(
                otherCourse,
                "Other Module",
                3
        );

        Long courseId = course.getId();
        Long firstId = first.getId();
        Long secondId = second.getId();

        flushAndClear();

        assertFalse(
                moduleRepository
                        .existsByCourse_IdAndSortOrderAndIdNot(
                                courseId,
                                1,
                                firstId
                        )
        );

        assertTrue(
                moduleRepository
                        .existsByCourse_IdAndSortOrderAndIdNot(
                                courseId,
                                1,
                                secondId
                        )
        );

        assertFalse(
                moduleRepository
                        .existsByCourse_IdAndSortOrderAndIdNot(
                                courseId,
                                3,
                                firstId
                        )
        );
    }

    // =========================================================
    // Phase 8: LessonRepository integration tests
    // CM11 - CM13
    // =========================================================

    // CM11
    @Test
    void shouldExcludeCurrentLessonFromSortOrderConflict() {

        Course course = createCourse(createInstructor());

        Module module = createModule(
                course,
                "Module One",
                1
        );

        Module otherModule = createModule(
                course,
                "Module Two",
                2
        );

        Lesson first = createLesson(
                module,
                "First Lesson",
                1,
                false
        );

        Lesson second = createLesson(
                module,
                "Second Lesson",
                2,
                false
        );

        createLesson(
                otherModule,
                "Other Lesson",
                3,
                false
        );

        Long moduleId = module.getId();
        Long firstId = first.getId();
        Long secondId = second.getId();

        flushAndClear();

        assertFalse(
                lessonRepository
                        .existsByModule_IdAndSortOrderAndIdNot(
                                moduleId,
                                1,
                                firstId
                        )
        );

        assertTrue(
                lessonRepository
                        .existsByModule_IdAndSortOrderAndIdNot(
                                moduleId,
                                1,
                                secondId
                        )
        );

        assertFalse(
                lessonRepository
                        .existsByModule_IdAndSortOrderAndIdNot(
                                moduleId,
                                3,
                                firstId
                        )
        );
    }

    // CM12
    @Test
    void shouldFindLessonOnlyWithinCorrectModuleAndCourse() {

        Course course = createCourse(createInstructor());

        Module module = createModule(
                course,
                "Module One",
                1
        );

        Module otherModule = createModule(
                course,
                "Module Two",
                2
        );

        Course otherCourse = createCourse(createInstructor());

        Lesson lesson = createLesson(
                module,
                "Scoped Lesson",
                1,
                false
        );

        Long lessonId = lesson.getId();
        Long moduleId = module.getId();
        Long courseId = course.getId();

        Long otherModuleId = otherModule.getId();
        Long otherCourseId = otherCourse.getId();

        flushAndClear();

        assertEquals(
                lessonId,
                lessonRepository
                        .findByIdAndModule_IdAndCourse_Id(
                                lessonId,
                                moduleId,
                                courseId
                        )
                        .orElseThrow()
                        .getId()
        );

        assertTrue(
                lessonRepository
                        .findByIdAndModule_IdAndCourse_Id(
                                lessonId,
                                otherModuleId,
                                courseId
                        )
                        .isEmpty()
        );

        assertTrue(
                lessonRepository
                        .findByIdAndModule_IdAndCourse_Id(
                                lessonId,
                                moduleId,
                                otherCourseId
                        )
                        .isEmpty()
        );
    }

    // CM13
    @Test
    void shouldFindOnlyPublishedLessonWithinCorrectScope() {

        Course course = createCourse(createInstructor());

        Module module = createModule(
                course,
                "Module One",
                1
        );

        Module otherModule = createModule(
                course,
                "Module Two",
                2
        );

        Course otherCourse = createCourse(createInstructor());

        Lesson published = createLesson(
                module,
                "Published Lesson",
                1,
                true
        );

        Lesson unpublished = createLesson(
                module,
                "Unpublished Lesson",
                2,
                false
        );

        Long publishedId = published.getId();
        Long unpublishedId = unpublished.getId();

        Long moduleId = module.getId();
        Long courseId = course.getId();

        Long otherModuleId = otherModule.getId();
        Long otherCourseId = otherCourse.getId();

        flushAndClear();

        assertEquals(
                publishedId,
                lessonRepository
                        .findByIdAndModule_IdAndCourse_IdAndPublishedTrue(
                                publishedId,
                                moduleId,
                                courseId
                        )
                        .orElseThrow()
                        .getId()
        );

        assertTrue(
                lessonRepository
                        .findByIdAndModule_IdAndCourse_IdAndPublishedTrue(
                                unpublishedId,
                                moduleId,
                                courseId
                        )
                        .isEmpty()
        );

        assertTrue(
                lessonRepository
                        .findByIdAndModule_IdAndCourse_IdAndPublishedTrue(
                                publishedId,
                                otherModuleId,
                                courseId
                        )
                        .isEmpty()
        );

        assertTrue(
                lessonRepository
                        .findByIdAndModule_IdAndCourse_IdAndPublishedTrue(
                                publishedId,
                                moduleId,
                                otherCourseId
                        )
                        .isEmpty()
        );
    }

    // CM16
    @Test
    void shouldFilterAdministrativeCoursesByStatusAndInstructor() {
        User owner = createInstructor();
        User other = createInstructor();
        Course first = createCourse(owner);
        Course second = createCourse(owner);
        Course excluded = createCourse(other);
        for (Course course : List.of(first, second, excluded)) {
            course.setStatus(CourseStatus.PUBLISHED);
            courseRepository.saveAndFlush(course);
        }
        createCourse(owner);
        Long ownerId = owner.getId();
        Long firstId = first.getId();
        Long secondId = second.getId();
        flushAndClear();

        Page<Course> page = courseRepository.findAllByStatusAndInstructor_Id(
                CourseStatus.PUBLISHED, ownerId,
                PageRequest.of(0, 1, Sort.by("id").ascending()));
        Page<Course> next = courseRepository.findAllByStatusAndInstructor_Id(
                CourseStatus.PUBLISHED, ownerId,
                PageRequest.of(1, 1, Sort.by("id").ascending()));
        assertEquals(2L, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertEquals(firstId, page.getContent().getFirst().getId());
        assertEquals(secondId, next.getContent().getFirst().getId());
        assertTrue(next.isLast());
    }

    // CM17
    @Test
    void shouldFilterAdministrativeCoursesByInstructorAndTitle() {
        User owner = createInstructor();
        User other = createInstructor();
        String keyword = "Admin-" + UUID.randomUUID();
        Course draft = createCourse(owner);
        draft.setTitle(keyword + " Draft");
        courseRepository.saveAndFlush(draft);
        Course published = createCourse(owner);
        published.setTitle(keyword + " Published");
        published.setStatus(CourseStatus.PUBLISHED);
        courseRepository.saveAndFlush(published);
        Course excluded = createCourse(other);
        excluded.setTitle(keyword + " Other");
        courseRepository.saveAndFlush(excluded);
        createCourse(owner);
        Long ownerId = owner.getId();
        Long draftId = draft.getId();
        Long publishedId = published.getId();
        flushAndClear();

        Page<Course> results = courseRepository
                .findAllByTitleContainingIgnoreCaseAndInstructor_Id(
                        keyword.toUpperCase(java.util.Locale.ROOT), ownerId,
                        PageRequest.of(0, 20, Sort.by("id").ascending()));
        assertEquals(2L, results.getTotalElements());
        assertEquals(List.of(draftId, publishedId),
                results.getContent().stream().map(Course::getId).toList());
    }

    // CM18
    @Test
    void shouldCombineAdministrativeStatusInstructorAndTitleFilters() {
        User owner = createInstructor();
        User other = createInstructor();
        String keyword = "Combined-" + UUID.randomUUID();
        Course matching = createCourse(owner);
        matching.setTitle(keyword + " Match");
        matching.setStatus(CourseStatus.PUBLISHED);
        courseRepository.saveAndFlush(matching);
        Course draft = createCourse(owner);
        draft.setTitle(keyword + " Draft");
        courseRepository.saveAndFlush(draft);
        Course unrelated = createCourse(owner);
        unrelated.setStatus(CourseStatus.PUBLISHED);
        courseRepository.saveAndFlush(unrelated);
        Course otherCourse = createCourse(other);
        otherCourse.setTitle(keyword + " Other");
        otherCourse.setStatus(CourseStatus.PUBLISHED);
        courseRepository.saveAndFlush(otherCourse);
        Long ownerId = owner.getId();
        Long matchingId = matching.getId();
        flushAndClear();

        Page<Course> results = courseRepository
                .findAllByStatusAndInstructor_IdAndTitleContainingIgnoreCase(
                        CourseStatus.PUBLISHED, ownerId,
                        keyword.toUpperCase(java.util.Locale.ROOT),
                        PageRequest.of(0, 20));
        assertEquals(1L, results.getTotalElements());
        assertEquals(matchingId, results.getContent().getFirst().getId());
        assertTrue(courseRepository
                .findAllByStatusAndInstructor_IdAndTitleContainingIgnoreCase(
                        CourseStatus.PUBLISHED, ownerId,
                        "UNKNOWN-" + UUID.randomUUID(), PageRequest.of(0, 20))
                .isEmpty());
    }
}
