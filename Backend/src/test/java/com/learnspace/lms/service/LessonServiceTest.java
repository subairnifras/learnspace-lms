package com.learnspace.lms.service;

import com.learnspace.lms.dto.lesson.CreateLessonRequest;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.repository.LessonProgressRepository;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.*;
import com.learnspace.lms.mapper.LessonMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.LessonRepository;
import com.learnspace.lms.repository.ModuleRepository;
import com.learnspace.lms.validation.RequestDtoValidator;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import com.learnspace.lms.security.CustomUserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static com.learnspace.lms.validation.json.LessonRequestParser.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LessonServiceTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private final CourseRepository courses = mock(CourseRepository.class);
    private final ModuleRepository modules = mock(ModuleRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final LessonProgressRepository progress = mock(LessonProgressRepository.class);
    private final LessonService service = new LessonService(courses, modules, lessons, progress,
            new CourseAccessService(enrollments), new RequestDtoValidator(FACTORY.getValidator()),
            new LessonMapper());
    private final User owner = user(1L);
    private final User other = user(2L);
    private final Course course = new Course(owner, "SE101", "Engineering");
    private final Module module = new Module(course, "Intro", 1);
    private final Lesson lesson = new Lesson(module, "Overview", 1);
    private final CreateLessonRequest create = parseCreate("""
            {"title":" Overview ","content":"Text","sortOrder":1,"videoUrl":"https://example.org/v"}
            """);

    @BeforeEach
    void setUp() {
        login(owner, INSTRUCTOR);
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(module, "id", 20L);
        persisted(lesson, 30L);
        lesson.setContent("Original");
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(courses.lockOwnedCourse(10L, 1L)).thenReturn(Optional.of(course));
        when(modules.findByIdAndCourse_Id(20L, 10L)).thenReturn(Optional.of(module));
        when(lessons.findByIdAndModule_IdAndCourse_Id(30L, 20L, 10L)).thenReturn(Optional.of(lesson));
        when(lessons.saveAndFlush(any(Lesson.class))).thenAnswer(call -> persisted(call.getArgument(0), 30L));
    }

    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "PUBLISHED"})
    void createsUnpublishedLessonUnderLockedCourse(CourseStatus status) {
        course.setStatus(status);
        var result = service.createLesson(10L, 20L, create);
        assertEquals(10L, result.courseId());
        assertEquals(20L, result.moduleId());
        assertEquals("Overview", result.title());
        assertEquals("Text", result.content());
        assertEquals("https://example.org/v", result.videoUrl());
        assertEquals(0, result.durationMinutes());
        assertFalse(result.published());
        var order = inOrder(courses, modules, lessons);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(modules).findByIdAndCourse_Id(20L, 10L);
        order.verify(lessons).existsByModule_IdAndSortOrder(20L, 1);
        order.verify(lessons).saveAndFlush(any(Lesson.class));
    }

    @Test
    void patchPreservesPublicationParentsAndOmittedFields() {
        lesson.setPublished(true);
        lesson.setVideoUrl("https://example.org/video");
        var result = service.updateLesson(10L, 20L, 30L, parseUpdate("""
                {"title":" New ","durationMinutes":5,"sortOrder":2,"videoUrl":null,
                 "resourceUrl":"https://example.org/doc"}
                """));
        assertTrue(result.published());
        assertEquals("Original", result.content());
        assertEquals("New", result.title());
        assertEquals(5, result.durationMinutes());
        assertEquals(2, result.sortOrder());
        assertNull(result.videoUrl());
        assertEquals("https://example.org/doc", result.resourceUrl());
        assertSame(module, lesson.getModule());
        assertSame(course, lesson.getCourse());
        verify(lessons).existsByModule_IdAndSortOrderAndIdNot(20L, 2, 30L);
    }

    @Test
    void clearsContentWithoutChangingOrder() {
        var result = service.updateLesson(10L, 20L, 30L, parseUpdate("""
                {"content":null,"sortOrder":1}
                """));
        assertNull(result.content());
        assertEquals(1, result.sortOrder());
        verify(lessons, never()).existsByModule_IdAndSortOrderAndIdNot(anyLong(), anyInt(), anyLong());
    }

    @Test
    void rejectsOrderConflictsBeforeMutation() {
        when(lessons.existsByModule_IdAndSortOrder(20L, 1)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> service.createLesson(10L, 20L, create));
        when(lessons.existsByModule_IdAndSortOrderAndIdNot(20L, 2, 30L)).thenReturn(true);
        var patch = parseUpdate("""
                {"sortOrder":2,"title":"Other"}
                """);
        assertThrows(ResourceConflictException.class, () -> service.updateLesson(10L, 20L, 30L, patch));
        assertEquals("Overview", lesson.getTitle());
        assertEquals(1, lesson.getSortOrder());
        verify(lessons, never()).saveAndFlush(any());
    }

    @Test
    void invalidInputCannotReachPersistence() {
        var bad = parseCreate("""
                {"title":" ","sortOrder":0}
                """);
        var patch = parseUpdate("""
                {"durationMinutes":null}
                """);
        assertThrows(RequestValidationException.class, () -> service.createLesson(10L, 20L, bad));
        assertThrows(RequestValidationException.class, () -> service.updateLesson(10L, 20L, 30L, patch));
        verify(lessons, never()).saveAndFlush(any());
    }

    @Test
    void rejectsInvalidIds() {
        assertThrows(RequestValidationException.class, () -> service.getLessons(null, 20L));
        assertThrows(RequestValidationException.class, () -> service.createLesson(10L, 0L, create));
        assertThrows(RequestValidationException.class, () -> service.deleteLesson(10L, 20L, -1L));
        verifyNoInteractions(courses, modules, lessons);
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "PUBLISHED"})
    void publishesOnceAndRejectsRepeatedTransition(CourseStatus status) {
        course.setStatus(status);
        assertTrue(service.publishLesson(10L, 20L, 30L).published());
        assertThrows(InvalidResourceStateException.class, () -> service.publishLesson(10L, 20L, 30L));
        verify(lessons).saveAndFlush(lesson);
    }

    @Test
    void finalPublishedLessonCannotBeDeletedOrUnpublished() {
        course.setStatus(PUBLISHED);
        lesson.setPublished(true);
        when(lessons.countByCourse_IdAndPublishedTrue(10L)).thenReturn(1L);
        assertThrows(InvalidResourceStateException.class, () -> service.unpublishLesson(10L, 20L, 30L));
        assertThrows(InvalidResourceStateException.class, () -> service.deleteLesson(10L, 20L, 30L));
        assertTrue(lesson.isPublished());
        verify(lessons, times(2)).countByCourse_IdAndPublishedTrue(10L);
        verify(lessons, never()).saveAndFlush(any());
        verify(lessons, never()).delete(any());
    }

    @Test
    void unpublishCountsAcrossEntireCourseAfterLockAndLeavesProgressAlone() {
        course.setStatus(PUBLISHED);
        lesson.setPublished(true);
        when(lessons.countByCourse_IdAndPublishedTrue(10L)).thenReturn(2L);
        assertFalse(service.unpublishLesson(10L, 20L, 30L).published());
        var order = inOrder(courses, modules, lessons);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(modules).findByIdAndCourse_Id(20L, 10L);
        order.verify(lessons).findByIdAndModule_IdAndCourse_Id(30L, 20L, 10L);
        order.verify(lessons).countByCourse_IdAndPublishedTrue(10L);
        order.verify(lessons).saveAndFlush(lesson);
        assertThrows(InvalidResourceStateException.class, () -> service.unpublishLesson(10L, 20L, 30L));
        verifyNoInteractions(progress);
    }

    @Test
    void draftCanLoseItsLastPublishedLesson() {
        lesson.setPublished(true);
        assertFalse(service.unpublishLesson(10L, 20L, 30L).published());
        lesson.setPublished(true);
        service.deleteLesson(10L, 20L, 30L);
        verify(lessons).delete(lesson);
        verify(lessons, never()).countByCourse_IdAndPublishedTrue(anyLong());
    }

    @Test
    void deletesPublishedLessonOnlyAfterLockCountAndProgressCheck() {
        course.setStatus(PUBLISHED);
        lesson.setPublished(true);
        when(lessons.countByCourse_IdAndPublishedTrue(10L)).thenReturn(2L);
        service.deleteLesson(10L, 20L, 30L);
        var order = inOrder(courses, lessons, progress);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(lessons).countByCourse_IdAndPublishedTrue(10L);
        order.verify(progress).existsByLesson_Id(30L);
        order.verify(lessons).delete(lesson);
        order.verify(lessons).flush();
    }

    @Test
    void deletingUnpublishedLessonDoesNotReducePublishedCount() {
        course.setStatus(PUBLISHED);
        service.deleteLesson(10L, 20L, 30L);
        verify(lessons, never()).countByCourse_IdAndPublishedTrue(anyLong());
        verify(lessons).delete(lesson);
    }

    @Test
    void anyProgressBlocksDeletion() {
        when(progress.existsByLesson_Id(30L)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> service.deleteLesson(10L, 20L, 30L));
        verify(lessons, never()).delete(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"fk_lesson_progress_lesson", "fk_lesson_progress_lesson_course"})
    void translatesConcurrentProgressReference(String name) {
        var failure = integrity("23503", name);
        doThrow(failure).when(lessons).flush();
        assertSame(failure, assertThrows(ResourceConflictException.class,
                () -> service.deleteLesson(10L, 20L, 30L)).getCause());
    }

    @Test
    void onlyKnownSortConstraintIsTranslated() {
        var conflict = integrity("23505", "uk_lessons_module_sort_order");
        var unknown = integrity("23505", "other");
        doThrow(conflict, unknown).when(lessons).saveAndFlush(any());
        assertSame(conflict, assertThrows(ResourceConflictException.class,
                () -> service.createLesson(10L, 20L, create)).getCause());
        assertSame(unknown, assertThrows(DataIntegrityViolationException.class,
                () -> service.createLesson(10L, 20L, create)));
    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"ADMIN", "STUDENT"})
    void nonInstructorsCannotWrite(RoleName role) {
        login(owner, role);
        denyWrites(AccessDeniedException.class);
        verifyNoInteractions(courses);
    }

    @Test
    void archivedCourseRejectsEveryWrite() {
        course.setStatus(ARCHIVED);
        denyWrites(InvalidResourceStateException.class);
    }

    @Test
    void otherInstructorCannotWriteOrReadProtectedLessons() {
        login(other, INSTRUCTOR);
        course.setStatus(PUBLISHED);
        denyWrites(ResourceNotFoundException.class);
        denyReads();
    }

    @Test
    void wrongParentOrMissingLessonIsConcealed() {
        assertThrows(ResourceNotFoundException.class, () -> service.getLessons(11L, 20L));
        assertThrows(ResourceNotFoundException.class, () -> service.getLesson(10L, 21L, 30L));
        assertThrows(ResourceNotFoundException.class, () -> service.publishLesson(10L, 21L, 30L));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteLesson(10L, 20L, 31L));
        verifyNoInteractions(progress);
        verify(lessons, never()).delete(any());
    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"ADMIN", "INSTRUCTOR"})
    void fullAccessIncludesDraftContentAndOrderedSummaries(RoleName role) {
        login(role == ADMIN ? other : owner, role);
        Lesson next = persisted(new Lesson(module, "Next", 2), 31L);
        when(lessons.findAllByModule_IdOrderBySortOrderAsc(20L)).thenReturn(List.of(lesson, next));
        var results = service.getLessons(10L, 20L);
        assertEquals(2, results.size());
        assertEquals("Overview", results.getFirst().title());
        assertEquals("Next", results.getLast().title());
        assertEquals("Original", service.getLesson(10L, 20L, 30L).content());
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void studentQueriesAreRestrictedToVisibleModulesAndPublishedLessons(CourseStatus status) {
        course.setStatus(status);
        login(other, STUDENT);
        Enrollment enrollment = new Enrollment(other, course);
        when(enrollments.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(enrollment));
        assertThrows(ResourceNotFoundException.class, () -> service.getLessons(10L, 20L));
        when(modules.findStudentModule(10L, 20L)).thenReturn(Optional.of(module));
        assertThrows(ResourceNotFoundException.class, () -> service.getLesson(10L, 20L, 30L));
        lesson.setPublished(true);
        when(lessons.findByIdAndModule_IdAndCourse_IdAndPublishedTrue(30L, 20L, 10L))
                .thenReturn(Optional.of(lesson));
        when(lessons.findAllByModule_IdAndPublishedTrueOrderBySortOrderAsc(20L)).thenReturn(List.of(lesson));
        assertTrue(service.getLesson(10L, 20L, 30L).published());
        enrollment.complete();
        assertEquals(30L, service.getLessons(10L, 20L).getFirst().id());
        verify(lessons, never()).findAllByModule_IdOrderBySortOrderAsc(anyLong());
        verify(lessons, never()).findByIdAndModule_IdAndCourse_Id(anyLong(), anyLong(), anyLong());
    }

    @Test
    void studentsCannotReadDraftOrIneligibleContent() {
        login(other, STUDENT);
        denyReads();
        course.setStatus(PUBLISHED);
        denyReads();
        Enrollment cancelled = new Enrollment(other, course);
        cancelled.cancel();
        when(enrollments.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(cancelled));
        denyReads();
    }

    private void denyReads() {
        assertThrows(ResourceNotFoundException.class, () -> service.getLessons(10L, 20L));
        assertThrows(ResourceNotFoundException.class, () -> service.getLesson(10L, 20L, 30L));
        verifyNoInteractions(modules, lessons);
    }

    private void denyWrites(Class<? extends RuntimeException> expected) {
        var patch = parseUpdate("""
                {"title":"Changed"}
                """);
        assertThrows(expected, () -> service.createLesson(10L, 20L, create));
        assertThrows(expected, () -> service.updateLesson(10L, 20L, 30L, patch));
        assertThrows(expected, () -> service.deleteLesson(10L, 20L, 30L));
        assertThrows(expected, () -> service.publishLesson(10L, 20L, 30L));
        assertThrows(expected, () -> service.unpublishLesson(10L, 20L, 30L));
        verifyNoInteractions(modules, lessons, progress);
    }

    private static Lesson persisted(Lesson lesson, long id) {
        ReflectionTestUtils.setField(lesson, "id", id);
        ReflectionTestUtils.setField(lesson, "createdAt", Instant.EPOCH);
        ReflectionTestUtils.setField(lesson, "updatedAt", Instant.EPOCH.plusSeconds(1));
        return lesson;
    }

    private static User user(long id) {
        User user = new User("Test", "User", "user" + id + "@example.org", "unused");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static void login(User user, RoleName role) {
        var principal = new CustomUserDetails(user, Set.of(role));
        principal.eraseCredentials();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }

    private static DataIntegrityViolationException integrity(String state, String name) {
        return new DataIntegrityViolationException("database failure",
                new ConstraintViolationException("constraint", new SQLException("conflict", state), name));
    }
}
