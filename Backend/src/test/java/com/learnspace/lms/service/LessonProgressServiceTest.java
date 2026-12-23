package com.learnspace.lms.service;

import com.learnspace.lms.dto.progress.LessonProgressResponse.State;
import com.learnspace.lms.dto.progress.ResumeResponse.Reason;
import com.learnspace.lms.entity.*;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.ProgressResourceNotFoundException;
import com.learnspace.lms.exception.ReadOnlyProgressException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.mapper.LessonProgressMapper;
import com.learnspace.lms.repository.*;
import com.learnspace.lms.repository.LessonProgressRepository.LessonRow;
import com.learnspace.lms.repository.LessonProgressRepository.StudentRow;
import com.learnspace.lms.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.RoleName.INSTRUCTOR;
import static com.learnspace.lms.enums.RoleName.STUDENT;
import static com.learnspace.lms.service.LessonProgressQueryPolicy.Listing.*;
import static com.learnspace.lms.service.LessonProgressQueryPolicy.pageRequest;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LessonProgressServiceTest {
    private final CourseRepository courses = mock(CourseRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final LessonProgressRepository progress = mock(LessonProgressRepository.class);
    private final LessonProgressMapper mapper = new LessonProgressMapper();
    private final LessonProgressAccessService access = new LessonProgressAccessService(
            new EnrollmentAccessService(new CourseAccessService(enrollments), enrollments));
    private final LessonProgressService service = new LessonProgressService(courses, enrollments,
            lessons, progress, access, mapper, new ResumeLearningPolicy(mapper));
    private final User owner = user(1);
    private final User student = user(2);
    private final Course course = new Course(owner, "SE", "Engineering");
    private final Lesson lesson = new Lesson(new Module(course, "Basics", 1), "Intro", 1);
    private final Enrollment enrollment = new Enrollment(student, course);
    private LessonProgress stored;

    LessonProgressServiceTest() {
        ReflectionTestUtils.setField(course, "id", 10L);
        ReflectionTestUtils.setField(lesson, "id", 30L);
        course.setStatus(CourseStatus.PUBLISHED);
        lesson.setPublished(true);
        login(student, STUDENT);
    }

    private static User user(long id) {
        var user = new User("Test", "User", "test" + id + "@example.org", "unused");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private void login(User user, RoleName... roles) {
        var principal = new CustomUserDetails(user, Set.of(roles));
        principal.eraseCredentials();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private LessonRow projection() {
        var row = mock(LessonRow.class);
        when(row.getCourseId()).thenReturn(10L);
        when(row.getModuleId()).thenReturn(20L);
        when(row.getLessonId()).thenReturn(30L);
        when(row.getLessonTitle()).thenReturn("Intro");
        when(row.getState()).thenReturn(stored == null ? "NOT_STARTED"
                : stored.isCompleted() ? "COMPLETED" : "IN_PROGRESS");
        if (stored != null) {
            when(row.getLastAccessedAt()).thenReturn(stored.getLastAccessedAt());
            when(row.getCompletedAt()).thenReturn(stored.getCompletedAt());
        }
        return row;
    }

    private void prepareWrite() {
        when(progress.findVisibleCourseId(2, 30)).thenReturn(Optional.of(10L));
        when(courses.lockForProgress(10)).thenReturn(Optional.of(course));
        when(enrollments.lockForProgress(2, 10)).thenReturn(Optional.of(enrollment));
        when(lessons.findByIdAndCourse_Id(30L, 10L)).thenReturn(Optional.of(lesson));
        when(progress.lockProgress(2, 10, 30)).thenAnswer(i -> Optional.ofNullable(stored));
        when(progress.saveAndFlush(any(LessonProgress.class))).thenAnswer(i -> stored = i.getArgument(0));
        when(progress.findVisibleLesson(2, 30)).thenAnswer(i -> Optional.of(projection()));
    }

    private StudentRow summary(long done) {
        var row = mock(StudentRow.class);
        when(row.getCourseId()).thenReturn(10L);
        when(row.getCourseCode()).thenReturn("SE");
        when(row.getCourseTitle()).thenReturn("Engineering");
        when(row.getEnrollmentStatus()).thenReturn(EnrollmentStatus.ACTIVE);
        when(row.getTotalLessons()).thenReturn(3L);
        when(row.getCompletedLessons()).thenReturn(done);
        when(row.getLastAccessedAt()).thenReturn(Instant.EPOCH);
        when(row.getStudentId()).thenReturn(2L);
        when(row.getFirstName()).thenReturn("Test");
        when(row.getLastName()).thenReturn("User");
        return row;
    }

    @Test
    void firstAccessLocksParentsBeforeInsertAndReadsBackPersistedState() {
        prepareWrite();
        assertEquals(State.IN_PROGRESS, service.recordAccess(30).state());
        assertSame(student, stored.getStudent());
        assertSame(lesson, stored.getLesson());
        var order = inOrder(progress, courses, enrollments, lessons);
        order.verify(progress).findVisibleCourseId(2, 30);
        order.verify(courses).lockForProgress(10);
        order.verify(enrollments).lockForProgress(2, 10);
        order.verify(lessons).findByIdAndCourse_Id(30L, 10L);
        order.verify(progress).lockProgress(2, 10, 30);
        order.verify(progress).saveAndFlush(stored);
        order.verify(progress).findVisibleLesson(2, 30);
    }

    @Test
    void incompleteOnUnvisitedLessonDoesNotInsert() {
        prepareWrite();
        assertEquals(State.NOT_STARTED, service.markIncomplete(30).state());
        assertNull(stored);
        verify(progress, never()).saveAndFlush(any());
        verify(progress, never()).flush();
    }

    @Test
    void completionAndReversalAreIdempotentAndNeverCompleteEnrollment() {
        prepareWrite();
        var done = service.markCompleted(30);
        assertTrue(done.completed());
        assertEquals(done, service.markCompleted(30));
        var reversed = service.markIncomplete(30);
        assertEquals(State.IN_PROGRESS, reversed.state());
        assertNull(reversed.completedAt());
        assertEquals(reversed, service.markIncomplete(30));
        assertTrue(service.markCompleted(30).completed());
        verify(progress, times(1)).saveAndFlush(any());
        verify(progress, times(2)).flush();
        assertEquals(EnrollmentStatus.ACTIVE, enrollment.getStatus());
    }

    @Test
    void revisitRefreshesAccessAndPreservesCompletion() {
        prepareWrite();
        stored = new LessonProgress(student, lesson);
        stored.markCompleted();
        ReflectionTestUtils.setField(stored, "completedAt", Instant.EPOCH);
        ReflectionTestUtils.setField(stored, "lastAccessedAt", Instant.EPOCH);
        var response = service.recordAccess(30);
        assertEquals(Instant.EPOCH, response.completedAt());
        assertTrue(response.lastAccessedAt().isAfter(Instant.EPOCH));
        verify(progress).flush();
    }

    @Test
    void missingScopeStopsBeforeLocking() {
        assertThrows(ProgressResourceNotFoundException.class, () -> service.markCompleted(30));
        verifyNoInteractions(courses, enrollments, lessons);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cancelled", "unpublished", "archived", "completed"})
    void rechecksEligibilityAfterLockingEvenForNoOp(String change) {
        prepareWrite();
        switch (change) {
            case "cancelled" -> enrollment.cancel();
            case "unpublished" -> lesson.setPublished(false);
            case "archived" -> course.setStatus(CourseStatus.ARCHIVED);
            case "completed" -> enrollment.complete();
        }
        if (change.equals("cancelled") || change.equals("unpublished")) {
            assertThrows(ProgressResourceNotFoundException.class, () -> service.markIncomplete(30));
        } else {
            assertThrows(ReadOnlyProgressException.class, () -> service.markIncomplete(30));
        }
        verify(progress, never()).lockProgress(anyLong(), anyLong(), anyLong());
        verify(progress, never()).saveAndFlush(any());
    }

    @Test
    void flushFailurePropagatesWithoutSuccessResponse() {
        prepareWrite();
        var failure = new DataIntegrityViolationException("unexpected constraint");
        doThrow(failure).when(progress).saveAndFlush(any());
        assertSame(failure, assertThrows(DataIntegrityViolationException.class, () -> service.recordAccess(30)));
        verify(progress, never()).findVisibleLesson(anyLong(), anyLong());
    }

    @Test
    void readsAreScopedAndNeverCreateRecords() {
        var row = projection();
        var courseRow = summary(2);
        when(progress.findVisibleLesson(2, 30)).thenReturn(Optional.of(row));
        when(progress.findCourseSummary(2, 10)).thenReturn(Optional.of(courseRow));
        when(progress.findResumeCandidate(2, 10)).thenReturn(Optional.of(row));
        assertEquals(State.NOT_STARTED, service.getLessonProgress(30).state());
        assertEquals(new BigDecimal("66.67"), service.getCourseProgress(10).progressPercent());
        assertEquals(Reason.NEXT_NOT_STARTED, service.resumeLearning(10).reason());
        verify(progress, never()).saveAndFlush(any());
        verify(progress, never()).lockProgress(anyLong(), anyLong(), anyLong());
    }

    @Test
    void completedCurriculumDoesNotChangeEnrollment() {
        var row = summary(3);
        when(progress.findCourseSummary(2, 10)).thenReturn(Optional.of(row));
        assertEquals(Reason.ALL_COMPLETED, service.resumeLearning(10).reason());
        assertEquals(EnrollmentStatus.ACTIVE, service.getCourseProgress(10).enrollmentStatus());
        verifyNoInteractions(enrollments);
    }

    @Test
    void distinguishesHiddenCourseFromEmptyFilteredBreakdown() {
        assertThrows(ProgressResourceNotFoundException.class, () -> service.getLessonProgress(30));
        assertThrows(ProgressResourceNotFoundException.class, () -> service.resumeLearning(10));
        assertThrows(ProgressResourceNotFoundException.class,
                () -> service.getLessonBreakdown(10, "IN_PROGRESS", null, null));
        var row = summary(2);
        var page = pageRequest(LESSONS, null, null, null, null);
        when(progress.findCourseSummary(2, 10)).thenReturn(Optional.of(row));
        when(progress.findBreakdown(2, 10, "IN_PROGRESS", page)).thenReturn(Page.empty(page));
        assertTrue(service.getLessonBreakdown(10, "IN_PROGRESS", null, null).content().isEmpty());
    }

    @Test
    void personalOverviewUsesPrincipalAndNeverMapsStudent() {
        var row = summary(1);
        var page = pageRequest(MY, 0, 10, "courseCode", "asc");
        when(progress.findMyProgress(2, EnrollmentStatus.ACTIVE, page))
                .thenReturn(new PageImpl<>(List.of(row), page, 1));
        var result = service.getMyProgress("ACTIVE", 0, 10, "courseCode", "asc");
        assertEquals(new BigDecimal("33.33"), result.content().getFirst().progressPercent());
        verify(row, never()).getStudentId();
    }

    @Test
    void instructorReportChecksOwnershipAndScopesQuery() {
        login(student, INSTRUCTOR);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        assertThrows(ProgressResourceNotFoundException.class,
                () -> service.getCourseStudents(10, null, null, null, null, null));
        verifyNoInteractions(progress);
        login(owner, INSTRUCTOR);
        var page = pageRequest(STUDENTS, null, null, null, null);
        var row = summary(2);
        when(progress.findInstructorProgress(1, 10, null, page)).thenReturn(new PageImpl<>(List.of(row), page, 1));
        assertEquals(2L, service.getCourseStudents(10, null, null, null, null, null)
                .content().getFirst().student().id());
    }

    @Test
    void adminReportsRespectCourseAndCombinedFilters() {
        login(owner, RoleName.ADMIN);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        var roster = pageRequest(STUDENTS, null, null, null, null);
        when(progress.findAdminProgress(null, 10L, null, null, roster)).thenReturn(Page.empty(roster));
        assertTrue(service.getCourseStudents(10, null, null, null, null, null).content().isEmpty());
        var page = pageRequest(ADMIN, 0, 5, "progressPercent", "desc");
        var row = summary(3);
        when(progress.findAdminProgress(2L, 10L, 1L, EnrollmentStatus.ACTIVE, page))
                .thenReturn(new PageImpl<>(List.of(row), page, 1));
        var report = service.getAdminProgress(2L, 10L, 1L, "ACTIVE", 0, 5, "progressPercent", "desc");
        assertEquals(new BigDecimal("100.00"), report.content().getFirst().progress().progressPercent());
        assertThrows(AccessDeniedException.class, () -> service.recordAccess(30));
    }

    @Test
    void rejectsInvalidInputsAndWrongRolesBeforeDataAccess() {
        assertThrows(RequestValidationException.class, () -> service.recordAccess(0));
        assertThrows(RequestValidationException.class, () -> service.getMyProgress("CANCELLED", 0, 5, null, null));
        assertThrows(AccessDeniedException.class, () -> service.getCourseStudents(10, null, null, null, null, null));
        assertThrows(AccessDeniedException.class,
                () -> service.getAdminProgress(null, null, null, null, null, null, null, null));
        login(owner, RoleName.ADMIN);
        assertThrows(RequestValidationException.class,
                () -> service.getAdminProgress(-1L, null, null, null, null, null, null, null));
        verifyNoInteractions(progress, courses, lessons, enrollments);
    }
}
