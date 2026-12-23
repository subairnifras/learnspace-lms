package com.learnspace.lms.repository;

import com.learnspace.lms.entity.*;
import com.learnspace.lms.entity.Module;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.UUID;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class LessonProgressManagementIntegrationTest extends AbstractRepositoryIntegrationTest {
    @Autowired LessonProgressRepository progress;
    private User owner, student, other;
    private Course course;
    private Enrollment enrollment;
    private Lesson first, second, hidden;
    private long sid, cid;
    private final PageRequest page = PageRequest.of(0, 1);

    private <T> T save(T entity) {
        entityManager.persist(entity);
        return entity;
    }

    private User user() {
        return save(new User("Test", "Student", UUID.randomUUID() + "@example.org", "unused"));
    }

    private Course published() {
        Course c = new Course(owner, UUID.randomUUID().toString(), "Test");
        c.setStatus(PUBLISHED);
        return save(c);
    }

    private Lesson lesson(Module module, int order, boolean visible) {
        Lesson lesson = new Lesson(module, "Lesson " + order, order);
        lesson.setPublished(visible);
        return save(lesson);
    }

    @BeforeEach
    void setup() {
        owner = user();
        student = user();
        other = user();
        course = published();
        sid = student.getId();
        cid = course.getId();
        enrollment = save(new Enrollment(student, course));
        save(new Enrollment(other, course));
        Module module = save(new Module(course, "First", 1));
        second = lesson(save(new Module(course, "Second", 2)), 1, true);
        first = lesson(module, 1, true);
        hidden = lesson(module, 2, false);
        entityManager.flush();
    }

    private void complete(User user, Lesson lesson) {
        var row = new LessonProgress(user, lesson);
        row.markCompleted();
        save(row);
    }

    @Test
    void visibleLessonRequiresEnrollmentAndPublicationButNoProgress() {
        complete(other, first);
        flushAndClear();
        assertEquals(cid, progress.findVisibleCourseId(sid, first.getId()).orElseThrow());
        assertTrue(progress.findVisibleCourseId(owner.getId(), first.getId()).isEmpty());
        assertTrue(progress.findVisibleLesson(sid, hidden.getId()).isEmpty());
        var row = progress.findVisibleLesson(sid, first.getId()).orElseThrow();
        assertEquals("NOT_STARTED", row.getState());
        assertNull(row.getLastAccessedAt());
        assertEquals(first.getTitle(), row.getLessonTitle());
        assertEquals(first.getModule().getId(), row.getModuleId());
    }

    @Test
    void filtersBeforeCountingAndUsesCurriculumOrder() {
        complete(student, second);
        complete(student, hidden);
        flushAndClear();
        var all = progress.findBreakdown(sid, cid, null, page);
        assertEquals(2, all.getTotalElements());
        assertEquals(first.getId(), all.getContent().getFirst().getLessonId());
        var done = progress.findBreakdown(sid, cid, "COMPLETED", page);
        assertEquals(1, done.getTotalElements());
        assertEquals(second.getId(), done.getContent().getFirst().getLessonId());
        assertTrue(progress.findBreakdown(sid, cid, "IN_PROGRESS", page).isEmpty());
        assertEquals(1, progress.findBreakdown(sid, cid, "NOT_STARTED", page).getTotalElements());
    }

    @Test
    void resumeIgnoresHiddenAndCompletedLessonsAndBreaksTiesByProgressId() {
        assertEquals(first.getId(), progress.findResumeCandidate(sid, cid).orElseThrow().getLessonId());
        var a = save(new LessonProgress(student, first));
        var b = save(new LessonProgress(student, second));
        save(new LessonProgress(student, hidden));
        entityManager.flush();
        jdbcTemplate.update("update lesson_progress set last_accessed_at = current_timestamp where student_id=?", sid);
        assertEquals(second.getId(), progress.findResumeCandidate(sid, cid).orElseThrow().getLessonId());
        b.markCompleted();
        entityManager.flush();
        assertEquals(first.getId(), progress.findResumeCandidate(sid, cid).orElseThrow().getLessonId());
        a.markCompleted();
        flushAndClear();
        assertTrue(progress.findResumeCandidate(sid, cid).isEmpty());
    }

    @Test
    void summariesExcludeHiddenWorkAndIncludeNoActivity() {
        complete(student, hidden);
        complete(student, first);
        flushAndClear();
        var row = progress.findCourseSummary(sid, cid).orElseThrow();
        assertEquals(2, row.getTotalLessons());
        assertEquals(1, row.getCompletedLessons());
        assertEquals(ACTIVE, row.getEnrollmentStatus());
        assertNotNull(row.getLastAccessedAt());
        var empty = progress.findCourseSummary(other.getId(), cid).orElseThrow();
        assertEquals(0, empty.getCompletedLessons());
        assertNull(empty.getLastAccessedAt());
    }

    @Test
    void rosterIsOwnerScopedAndSortedByNumericProgress() {
        complete(student, first);
        flushAndClear();
        var sorted = PageRequest.of(0, 1, Sort.by("progressPercent", "enrollmentId").descending());
        var roster = progress.findInstructorProgress(owner.getId(), cid, ACTIVE, sorted);
        assertEquals(2, roster.getTotalElements());
        assertEquals(sid, roster.getContent().getFirst().getStudentId());
        assertEquals("Test", roster.getContent().getFirst().getFirstName());
        assertTrue(progress.findInstructorProgress(sid, cid, null, page).isEmpty());
        assertTrue(progress.findInstructorProgress(owner.getId(), cid, COMPLETED, page).isEmpty());
    }

    @Test
    void adminFiltersAreConjunctiveAndNullDatesSortLast() {
        complete(other, first);
        flushAndClear();
        var sorted = PageRequest.of(0, 1, Sort.by(Sort.Order.desc("lastAccessedAt").nullsLast(),
                Sort.Order.desc("enrollmentId")));
        var roster = progress.findAdminProgress(null, cid, null, null, sorted);
        assertEquals(2, roster.getTotalElements());
        assertEquals(other.getId(), roster.getContent().getFirst().getStudentId());
        assertEquals(1, progress.findAdminProgress(sid, cid, owner.getId(), ACTIVE, page).getTotalElements());
        assertTrue(progress.findAdminProgress(sid, cid, sid, null, page).isEmpty());
        assertTrue(progress.findAdminProgress(sid, cid, owner.getId(), COMPLETED, page).isEmpty());
    }

    @Test
    void overviewIncludesEmptyCoursesAndArchivedCompletedEnrollments() {
        var empty = published();
        save(new Enrollment(student, empty));
        enrollment.complete();
        course.setStatus(ARCHIVED);
        flushAndClear();
        var sorted = PageRequest.of(0, 1, Sort.by("courseCode", "enrollmentId"));
        assertEquals(2, progress.findMyProgress(sid, null, sorted).getTotalElements());
        assertEquals(0, progress.findCourseSummary(sid, empty.getId()).orElseThrow().getTotalLessons());
        assertEquals(cid, progress.findMyProgress(sid, COMPLETED, sorted).getContent().getFirst().getCourseId());
        assertTrue(progress.findVisibleLesson(sid, first.getId()).isPresent());
    }

    @Test
    void cancellationAndDraftConcealRecordsFromEveryPopulation() {
        enrollment.cancel();
        flushAndClear();
        assertTrue(progress.findVisibleCourseId(sid, first.getId()).isEmpty());
        assertTrue(progress.findCourseSummary(sid, cid).isEmpty());
        assertTrue(progress.findBreakdown(sid, cid, null, page).isEmpty());
        assertTrue(progress.findResumeCandidate(sid, cid).isEmpty());
        assertEquals(1, progress.findInstructorProgress(owner.getId(), cid, null, page).getTotalElements());
        entityManager.find(Course.class, cid).setStatus(DRAFT);
        flushAndClear();
        assertTrue(progress.findMyProgress(other.getId(), null, page).isEmpty());
        assertTrue(progress.findAdminProgress(null, cid, null, null, page).isEmpty());
    }
}
