package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LessonProgressRepositoryIntegrationTest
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

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private LessonProgressRepository lessonProgressRepository;

    // Test fixture helpers

    private User createUser(RoleName roleName) {

        User user = userRepository.saveAndFlush(
                new User(
                        "Integration",
                        roleName.name(),
                        "progress-" + UUID.randomUUID()
                                + "@example.test",
                        "test-password-hash"
                )
        );

        Role role = roleRepository
                .findByName(roleName)
                .orElseThrow();

        userRoleRepository.saveAndFlush(
                new UserRole(user, role)
        );

        return user;
    }

    private Course createCourse() {

        User instructor = createUser(
                RoleName.INSTRUCTOR
        );

        Course course = new Course(
                instructor,
                "IT-" + UUID.randomUUID(),
                "Learning Progress Test Course"
        );

        course.setStatus(CourseStatus.PUBLISHED);

        return courseRepository.saveAndFlush(course);
    }

    private Module createModule(Course course) {

        return moduleRepository.saveAndFlush(
                new Module(
                        course,
                        "Progress Test Module",
                        1
                )
        );
    }

    private Lesson createLesson(
            Module module,
            int sortOrder,
            boolean published
    ) {

        Lesson lesson = new Lesson(
                module,
                "Lesson " + sortOrder,
                sortOrder
        );

        lesson.setPublished(published);

        return lessonRepository.saveAndFlush(lesson);
    }

    private User createEnrolledStudent(Course course) {

        User student = createUser(RoleName.STUDENT);

        enrollmentRepository.saveAndFlush(
                new Enrollment(student, course)
        );

        return student;
    }

    private LessonProgress createProgress(
            User student,
            Lesson lesson
    ) {

        return lessonProgressRepository.saveAndFlush(
                new LessonProgress(student, lesson)
        );
    }

    private LessonProgress completeProgress(
            User student,
            Lesson lesson
    ) {

        LessonProgress progress = createProgress(
                student,
                lesson
        );

        progress.markCompleted();

        return lessonProgressRepository
                .saveAndFlush(progress);
    }

    // IT037
    @Test
    void shouldCreateAndRetrieveLessonProgress() {

        Course course = createCourse();

        Module module = createModule(course);

        Lesson lesson = createLesson(module, 1, true);

        User student = createEnrolledStudent(course);

        LessonProgress progress = createProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();
        Long studentId = student.getId();
        Long lessonId = lesson.getId();
        Long courseId = course.getId();

        flushAndClear();

        LessonProgress retrieved = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        assertEquals(
                studentId,
                retrieved.getStudent().getId()
        );

        assertEquals(
                lessonId,
                retrieved.getLesson().getId()
        );

        assertEquals(
                courseId,
                retrieved.getCourse().getId()
        );

        assertFalse(retrieved.isCompleted());

        assertNull(retrieved.getCompletedAt());

        assertNotNull(retrieved.getLastAccessedAt());
    }

    // IT038
    @Test
    void shouldFindProgressByStudentAndLesson() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User student = createEnrolledStudent(course);

        LessonProgress progress = createProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();
        Long studentId = student.getId();
        Long lessonId = lesson.getId();

        flushAndClear();

        assertTrue(
                lessonProgressRepository
                        .existsByStudent_IdAndLesson_Id(
                                studentId,
                                lessonId
                        )
        );

        LessonProgress retrieved = lessonProgressRepository
                .findByStudent_IdAndLesson_Id(
                        studentId,
                        lessonId
                )
                .orElseThrow();

        assertEquals(progressId, retrieved.getId());
    }

    // IT039
    @Test
    void shouldMarkLessonAsCompleted() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User student = createEnrolledStudent(course);

        LessonProgress progress = completeProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();

        flushAndClear();

        LessonProgress retrieved = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        assertTrue(retrieved.isCompleted());

        assertNotNull(retrieved.getCompletedAt());

        assertNotNull(retrieved.getLastAccessedAt());

        assertFalse(
                retrieved.getLastAccessedAt()
                        .isBefore(retrieved.getCompletedAt())
        );
    }

    // IT040
    @Test
    void shouldMarkCompletedLessonAsIncomplete() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User student = createEnrolledStudent(course);

        LessonProgress progress = completeProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();

        progress.markIncomplete();

        lessonProgressRepository.saveAndFlush(progress);

        flushAndClear();

        LessonProgress retrieved = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        assertFalse(retrieved.isCompleted());

        assertNull(retrieved.getCompletedAt());

        assertNotNull(retrieved.getLastAccessedAt());
    }

    // IT041
    @Test
    void shouldPreserveOriginalCompletionTimestamp() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User student = createEnrolledStudent(course);

        LessonProgress progress = completeProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();

        flushAndClear();

        LessonProgress retrieved = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        Instant originalCompletionTime =
                retrieved.getCompletedAt();

        retrieved.markCompleted();

        lessonProgressRepository.saveAndFlush(retrieved);

        flushAndClear();

        LessonProgress updated = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        assertTrue(updated.isCompleted());

        assertEquals(
                originalCompletionTime,
                updated.getCompletedAt()
        );
    }

    // IT042
    @Test
    void shouldRecordLessonAccess() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User student = createEnrolledStudent(course);

        LessonProgress progress = createProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();

        flushAndClear();

        LessonProgress retrieved = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        Instant previousAccess =
                retrieved.getLastAccessedAt();

        retrieved.recordAccess();

        lessonProgressRepository.saveAndFlush(retrieved);

        flushAndClear();

        LessonProgress updated = lessonProgressRepository
                .findById(progressId)
                .orElseThrow();

        assertFalse(
                updated.getLastAccessedAt()
                        .isBefore(previousAccess)
        );

        assertFalse(updated.isCompleted());

        assertNull(updated.getCompletedAt());
    }

    // IT043
    @Test
    void shouldRetrieveStudentProgressAcrossCourses() {

        Course courseOne = createCourse();
        Course courseTwo = createCourse();

        Lesson lessonOne = createLesson(
                createModule(courseOne),
                1,
                true
        );

        Lesson lessonTwo = createLesson(
                createModule(courseTwo),
                1,
                true
        );

        User student = createEnrolledStudent(courseOne);

        enrollmentRepository.saveAndFlush(
                new Enrollment(student, courseTwo)
        );

        completeProgress(student, lessonOne);

        createProgress(student, lessonTwo);

        Long studentId = student.getId();

        flushAndClear();

        assertEquals(
                2,
                lessonProgressRepository
                        .findAllByStudent_Id(studentId)
                        .size()
        );

        assertEquals(
                1L,
                lessonProgressRepository
                        .countByStudent_IdAndCompletedTrue(
                                studentId
                        )
        );

        assertEquals(
                2,
                lessonProgressRepository
                        .findAllByStudent_IdOrderByLastAccessedAtDesc(
                                studentId
                        )
                        .size()
        );
    }

    // IT044
    @Test
    void shouldRetrieveCourseSpecificProgress() {

        Course course = createCourse();

        Module module = createModule(course);

        Lesson lessonOne = createLesson(module, 1, true);

        Lesson lessonTwo = createLesson(module, 2, true);

        Lesson lessonThree = createLesson(module, 3, true);

        User student = createEnrolledStudent(course);

        completeProgress(student, lessonOne);

        completeProgress(student, lessonTwo);

        createProgress(student, lessonThree);

        Long studentId = student.getId();
        Long courseId = course.getId();

        flushAndClear();

        List<LessonProgress> allProgress =
                lessonProgressRepository
                        .findAllByStudent_IdAndCourse_Id(
                                studentId,
                                courseId
                        );

        assertEquals(3, allProgress.size());

        assertEquals(
                2,
                lessonProgressRepository
                        .findAllByStudent_IdAndCourse_IdAndCompletedTrue(
                                studentId,
                                courseId
                        )
                        .size()
        );

        assertEquals(
                2L,
                lessonProgressRepository
                        .countByStudent_IdAndCourse_IdAndCompletedTrue(
                                studentId,
                                courseId
                        )
        );
    }

    // IT045
    @Test
    void shouldCalculatePublishedCourseProgress() {

        Course course = createCourse();

        Module module = createModule(course);

        Lesson lessonOne = createLesson(module, 1, true);

        Lesson lessonTwo = createLesson(module, 2, true);

        createLesson(module, 3, true);

        createLesson(module, 4, true);

        Lesson unpublishedLesson =
                createLesson(module, 5, false);

        User student = createEnrolledStudent(course);

        completeProgress(student, lessonOne);

        completeProgress(student, lessonTwo);

        completeProgress(student, unpublishedLesson);

        Long studentId = student.getId();
        Long courseId = course.getId();

        flushAndClear();

        long totalPublishedLessons =
                lessonRepository
                        .countByCourse_IdAndPublishedTrue(
                                courseId
                        );

        long completedPublishedLessons =
                lessonProgressRepository
                        .countByStudent_IdAndCourse_IdAndCompletedTrueAndLesson_PublishedTrue(
                                studentId,
                                courseId
                        );

        assertEquals(4L, totalPublishedLessons);

        assertEquals(2L, completedPublishedLessons);

        assertEquals(
                3L,
                lessonProgressRepository
                        .countByStudent_IdAndCourse_IdAndCompletedTrue(
                                studentId,
                                courseId
                        )
        );

        double progressPercentage =
                totalPublishedLessons == 0
                        ? 0.0
                        : (completedPublishedLessons * 100.0)
                                / totalPublishedLessons;

        assertEquals(
                50.0,
                progressPercentage,
                0.001
        );
    }

    // IT046
    @Test
    void shouldRetrieveMostRecentlyAccessedLesson() {

        Course course = createCourse();

        Module module = createModule(course);

        Lesson lessonOne = createLesson(module, 1, true);

        Lesson lessonTwo = createLesson(module, 2, true);

        User student = createEnrolledStudent(course);

        LessonProgress first = createProgress(
                student,
                lessonOne
        );

        LessonProgress second = createProgress(
                student,
                lessonTwo
        );

        Long firstId = first.getId();
        Long secondId = second.getId();
        Long studentId = student.getId();
        Long courseId = course.getId();

        // Set deterministic access times for ordering.

        jdbcTemplate.update(
                """
                UPDATE lesson_progress
                SET last_accessed_at =
                    CURRENT_TIMESTAMP - INTERVAL '2 minutes'
                WHERE id = ?
                """,
                firstId
        );

        jdbcTemplate.update(
                """
                UPDATE lesson_progress
                SET last_accessed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                secondId
        );

        flushAndClear();

        LessonProgress latest = lessonProgressRepository
                .findFirstByStudent_IdAndCourse_IdOrderByLastAccessedAtDescIdDesc(
                        studentId,
                        courseId
                )
                .orElseThrow();

        assertEquals(secondId, latest.getId());

        assertEquals(
                lessonTwo.getId(),
                latest.getLesson().getId()
        );
    }

    // IT047
    @Test
    void shouldCountStudentsWhoCompletedLesson() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User studentOne = createEnrolledStudent(course);

        User studentTwo = createEnrolledStudent(course);

        User studentThree = createEnrolledStudent(course);

        completeProgress(studentOne, lesson);

        completeProgress(studentTwo, lesson);

        createProgress(studentThree, lesson);

        Long lessonId = lesson.getId();

        flushAndClear();

        assertEquals(
                2L,
                lessonProgressRepository
                        .countByLesson_IdAndCompletedTrue(
                                lessonId
                        )
        );
    }

    // IT048
    @Test
    void shouldDeleteLessonProgressWithoutDeletingParents() {

        Course course = createCourse();

        Lesson lesson = createLesson(
                createModule(course),
                1,
                true
        );

        User student = createEnrolledStudent(course);

        LessonProgress progress = createProgress(
                student,
                lesson
        );

        Long progressId = progress.getId();
        Long studentId = student.getId();
        Long lessonId = lesson.getId();
        Long courseId = course.getId();

        lessonProgressRepository.delete(progress);

        flushAndClear();

        assertFalse(
                lessonProgressRepository.existsById(
                        progressId
                )
        );

        assertTrue(
                userRepository.existsById(studentId)
        );

        assertTrue(
                lessonRepository.existsById(lessonId)
        );

        assertTrue(
                courseRepository.existsById(courseId)
        );

        assertTrue(
                enrollmentRepository
                        .existsByStudent_IdAndCourse_Id(
                                studentId,
                                courseId
                        )
        );
    }
}