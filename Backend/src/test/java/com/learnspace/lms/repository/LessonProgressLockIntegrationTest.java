package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.LessonProgress;
import com.learnspace.lms.entity.Module;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.util.UUID;

import static com.learnspace.lms.enums.CourseStatus.*;
import static org.junit.jupiter.api.Assertions.*;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class LessonProgressLockIntegrationTest extends AbstractRepositoryIntegrationTest {

    @Autowired PlatformTransactionManager transactions;
    @Autowired CourseRepository courses;
    @Autowired EnrollmentRepository enrollments;

    @Autowired LessonProgressRepository progress;
    private TransactionTemplate tx;
    private User owner, student;
    private Course course;
    private Module module;
    private Lesson lesson;

    @BeforeEach
    void createFixture() {
        tx = independentTransaction();
        tx.executeWithoutResult(status -> {
            String key = UUID.randomUUID().toString();
            owner = new User("Lock", "Owner", "owner-" + key + "@example.org", "unused");
            student = new User("Lock", "Student", "student-" + key + "@example.org", "unused");
            entityManager.persist(owner);
            entityManager.persist(student);
            course = new Course(owner, key, "Progress lock test");
            course.setStatus(PUBLISHED);
            entityManager.persist(course);
            module = new Module(course, "Module", 1);
            entityManager.persist(module);
            lesson = new Lesson(module, "Lesson", 1);
            lesson.setPublished(true);
            entityManager.persist(lesson);
            entityManager.persist(new Enrollment(student, course));
        });
    }

    @AfterEach
    void cleanup() {
        if (course == null || course.getId() == null) {
            return;
        }
        tx.executeWithoutResult(status -> {
            long cid = course.getId();
            jdbcTemplate.update("delete from lesson_progress where course_id=? and student_id=?", cid, student.getId());
            jdbcTemplate.update("delete from enrollments where course_id=? and student_id=?", cid, student.getId());
            jdbcTemplate.update("delete from lessons where course_id=?", cid);
            jdbcTemplate.update("delete from modules where course_id=?", cid);
            jdbcTemplate.update("delete from courses where id=? and instructor_id=?", cid, owner.getId());
            jdbcTemplate.update("delete from users where id in (?,?)", student.getId(), owner.getId());
        });
    }

    @Test
    void locksRequireCallerTransaction() {
        assertThrows(IllegalTransactionStateException.class, () -> courses.lockForProgress(course.getId()));
        assertThrows(IllegalTransactionStateException.class, () ->
                enrollments.lockForProgress(student.getId(), course.getId()));
        assertThrows(IllegalTransactionStateException.class, () ->
                progress.lockProgress(student.getId(), course.getId(), lesson.getId()));
    }

    @Test
    void sharedCourseLocksAllowReadersButBlockCurriculumAndArchiveWriters() {
        long cid = course.getId();
        tx.executeWithoutResult(status -> {
            courses.lockForProgress(cid).orElseThrow();
            tx.executeWithoutResult(other -> {
                jdbcTemplate.execute("set local lock_timeout = '1s'");
                courses.lockForProgress(cid).orElseThrow();
            });
            assertBlocked(tx, () -> courses.lockOwnedCourse(cid, owner.getId()).orElseThrow());
            assertBlocked(tx, () -> courses.lockForEnrollment(cid).orElseThrow());
        });
        tx.executeWithoutResult(status -> {
            courses.lockOwnedCourse(cid, owner.getId()).orElseThrow().setStatus(ARCHIVED);
            assertBlocked(tx, () -> courses.lockForProgress(cid).orElseThrow());
        });
        tx.executeWithoutResult(status ->
                assertEquals(ARCHIVED, courses.lockForProgress(cid).orElseThrow().getStatus()));
    }

    @Test
    void firstVisitSerializesBeforeRowExistsAndExistingProgressRollsBack() {
        long cid = course.getId();
        long sid = student.getId();
        long lid = lesson.getId();
        tx.executeWithoutResult(status -> {
            courses.lockForProgress(cid).orElseThrow();
            enrollments.lockForProgress(sid, cid).orElseThrow();
            assertTrue(enrollments.lockForProgress(owner.getId(), cid).isEmpty());
            assertTrue(progress.lockProgress(sid, cid, lid).isEmpty());
            assertBlocked(tx, () -> {
                courses.lockForProgress(cid).orElseThrow();
                enrollments.lockForProgress(sid, cid).orElseThrow();
            });
            progress.saveAndFlush(new LessonProgress(student, lesson));
        });
        tx.executeWithoutResult(status -> {
            courses.lockForProgress(cid).orElseThrow();
            enrollments.lockForProgress(sid, cid).orElseThrow();
            var row = progress.lockProgress(sid, cid, lid).orElseThrow();
            assertTrue(progress.lockProgress(owner.getId(), cid, lid).isEmpty());
            assertTrue(progress.lockProgress(sid, -1, lid).isEmpty());
            // Probe the progress lock independently of its parent locks.
            assertBlocked(tx, () -> progress.lockProgress(sid, cid, lid).orElseThrow());
            row.markCompleted();
            progress.flush();
            status.setRollbackOnly();
        });
        assertFalse(progress.findByStudent_IdAndLesson_Id(sid, lid).orElseThrow().isCompleted());
    }

    private TransactionTemplate independentTransaction() {
        var tx = new TransactionTemplate(transactions);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        tx.setTimeout(15);
        return tx;
    }

    private void assertBlocked(TransactionTemplate tx, Runnable operation) {
        // JDBC and JPA translate lock timeouts differently. Check the PostgreSQL cause.
        var failure = assertThrows(DataAccessException.class, () -> tx.executeWithoutResult(status -> {
            jdbcTemplate.execute("set local lock_timeout = '400ms'");
            operation.run();
            status.setRollbackOnly();
        }));
        var sql = assertInstanceOf(SQLException.class, failure.getMostSpecificCause());
        assertEquals("55P03", sql.getSQLState());
    }
}
