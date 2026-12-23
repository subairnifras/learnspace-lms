package com.learnspace.lms.service;

import com.learnspace.lms.dto.progress.ResumeResponse.Reason;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.mapper.LessonProgressMapper;
import com.learnspace.lms.repository.LessonProgressRepository.LessonRow;
import com.learnspace.lms.security.CustomUserDetails;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=false",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("test")
// Deliberately no test transaction. Each service invocation must open its own transaction.
class LessonProgressTransactionIntegrationTest {
    @Autowired LessonProgressService service;
    @Autowired PlatformTransactionManager transactions;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean LessonProgressAccessService access;
    @MockitoSpyBean LessonProgressMapper mapper;

    private TransactionTemplate independent;
    private User owner;
    private User student;
    private Course course;
    private Module module;
    private Lesson lesson;
    private Enrollment enrollment;
    private boolean committed;

    @BeforeEach
    void setUp() {
        assertEquals("learnspace_lms_test", jdbc.queryForObject("select current_database()", String.class));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        independent = new TransactionTemplate(transactions);
        independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        independent.setTimeout(10);
        independent.executeWithoutResult(tx -> {
            String key = UUID.randomUUID().toString();
            owner = new User("Test", "Instructor", "owner-" + key + "@example.org", "unused");
            student = new User("Test", "Student", "student-" + key + "@example.org", "unused");
            em.persist(owner);
            em.persist(student);
            course = new Course(owner, key, "Transaction test");
            course.setStatus(CourseStatus.PUBLISHED);
            em.persist(course);
            module = new Module(course, "Module", 1);
            em.persist(module);
            lesson = new Lesson(module, "Lesson", 1);
            lesson.setPublished(true);
            em.persist(lesson);
            enrollment = new Enrollment(student, course);
            em.persist(enrollment);
        });
        committed = true;
        login(student, RoleName.STUDENT);
    }

    private void login(User user, RoleName role) {
        var principal = new CustomUserDetails(user, Set.of(role));
        principal.eraseCredentials();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        if (!committed) {
            return;
        }
        independent.executeWithoutResult(tx -> {
            jdbc.update("delete from lesson_progress where lesson_id=? and student_id=?", lesson.getId(), student.getId());
            jdbc.update("delete from enrollments where id=?", enrollment.getId());
            jdbc.update("delete from lessons where id=?", lesson.getId());
            jdbc.update("delete from modules where id=?", module.getId());
            jdbc.update("delete from courses where id=?", course.getId());
            jdbc.update("delete from users where id in (?,?)", owner.getId(), student.getId());
        });
    }

    private int completedCount() {
        return jdbc.queryForObject("""
                select count(*) from lesson_progress
                where student_id=? and lesson_id=? and is_completed
                """, Integer.class, student.getId(), lesson.getId());
    }

    private void commitCompletionDuringRead() {
        assertTrue(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
        assertEquals("repeatable read", jdbc.queryForObject("show transaction_isolation", String.class));
        assertEquals(0, completedCount());
        int reader = jdbc.queryForObject("select pg_backend_pid()", Integer.class);
        independent.executeWithoutResult(tx -> {
            assertNotEquals(reader, jdbc.queryForObject("select pg_backend_pid()", Integer.class));
            var row = new LessonProgress(student, lesson);
            row.markCompleted();
            em.persist(row);
        });
        assertEquals(0, completedCount());
    }

    @Test
    void resumeUsesOneSnapshotUntilTheNextRequest() {
        doAnswer(call -> {
            Object id = call.callRealMethod();
            commitCompletionDuringRead();
            return id;
        }).doCallRealMethod().when(access).requireStudentId();

        var before = service.resumeLearning(course.getId());
        assertEquals(Reason.NEXT_NOT_STARTED, before.reason());
        assertEquals(lesson.getId(), before.lesson().lessonId());
        assertEquals(1, completedCount());
        assertEquals(Reason.ALL_COMPLETED, service.resumeLearning(course.getId()).reason());
    }

    @Test
    void reportKeepsSnapshotAcrossScopeAndAggregateQueries() {
        login(owner, RoleName.INSTRUCTOR);
        doAnswer(call -> {
            call.callRealMethod();
            commitCompletionDuringRead();
            return null;
        }).doCallRealMethod().when(access).requireCourseReport(any(Course.class));

        var before = service.getCourseStudents(course.getId(), null, 0, 10, null, null);
        assertEquals(0, before.content().getFirst().progress().completedLessons());
        var after = service.getCourseStudents(course.getId(), null, 0, 10, null, null);
        assertEquals(1, after.content().getFirst().progress().completedLessons());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void failureAfterFlushRollsBackOnlyTheAttemptedWrite(boolean existing) {
        long id = lesson.getId();
        if (existing) {
            service.recordAccess(id);
        }
        var before = service.getLessonProgress(id);
        var failure = new IllegalStateException("Controlled failure after progress flush");
        doAnswer(call -> {
            assertEquals("read committed", jdbc.queryForObject("show transaction_isolation", String.class));
            assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            assertEquals(1, completedCount());
            throw failure;
        }).doCallRealMethod().when(mapper).toLessonResponse(any(LessonRow.class));

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.markCompleted(id)));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(before, service.getLessonProgress(id));
        assertEquals(existing ? 1 : 0, jdbc.queryForObject(
                "select count(*) from lesson_progress where lesson_id=? and student_id=?",
                Integer.class, id, student.getId()));
        assertEquals("ACTIVE", jdbc.queryForObject("select status from enrollments where id=?",
                String.class, enrollment.getId()));
        assertTrue(service.markCompleted(id).completed());
        assertEquals(1, completedCount());
    }

    @Test
    void entityTimestampsMatchDatabasePrecisionAcrossTransitions() {
        independent.executeWithoutResult(tx -> {
            var row = new LessonProgress(student, lesson);
            em.persist(row);
            assertRoundTrip(row);
            row.markCompleted();
            Instant original = row.getCompletedAt();
            assertEquals(original, row.getLastAccessedAt());
            assertRoundTrip(row);
            row.recordAccess();
            assertEquals(original, row.getCompletedAt());
            assertRoundTrip(row);
            row.markIncomplete();
            assertNull(row.getCompletedAt());
            assertRoundTrip(row);
        });
    }

    private void assertRoundTrip(LessonProgress row) {
        Instant accessTime = row.getLastAccessedAt();
        Instant completionTime = row.getCompletedAt();
        assertEquals(0, accessTime.getNano() % 1000);
        em.flush();
        em.refresh(row);
        assertEquals(accessTime, row.getLastAccessedAt());
        assertEquals(completionTime, row.getCompletedAt());
    }
}
