package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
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
class EnrollmentLockIntegrationTest extends AbstractRepositoryIntegrationTest {

    @Autowired PlatformTransactionManager transactions;
    @Autowired CourseRepository courses;
    @Autowired EnrollmentRepository enrollments;

    private record Fixture(long owner, long student, long course, long enrollment) {}

    @Test
    void locksRequireAnExistingTransaction() {
        assertThrows(IllegalTransactionStateException.class, () -> courses.lockForEnrollment(1L));
        assertThrows(IllegalTransactionStateException.class, () -> enrollments.lockForStudent(1L, 2L, 3L));
    }

    @Test
    void enrollmentAndArchivalUseTheSameCourseLock() {
        var tx = independentTransaction();
        var f = tx.execute(status -> seed());
        try {
            tx.executeWithoutResult(status -> {
                courses.lockForEnrollment(f.course()).orElseThrow();
                assertBlocked(tx, () -> courses.lockOwnedCourse(f.course(), f.owner()).orElseThrow());
                assertBlocked(tx, () -> courses.lockForEnrollment(f.course()).orElseThrow());
            });
            tx.executeWithoutResult(status -> {
                var course = courses.lockOwnedCourse(f.course(), f.owner()).orElseThrow();
                course.setStatus(ARCHIVED);
                assertBlocked(tx, () -> courses.lockForEnrollment(f.course()).orElseThrow());
            });
            tx.executeWithoutResult(status ->
                    assertEquals(ARCHIVED, courses.lockForEnrollment(f.course()).orElseThrow().getStatus()));
        } finally {
            cleanup(tx, f);
        }
    }

    @Test
    void lockedEnrollmentBlocksCompetingWritersAndActivityReadersUntilCommit() {
        var tx = independentTransaction();
        var f = tx.execute(status -> seed());
        try {
            tx.executeWithoutResult(status -> {
                long parent = enrollments.findCourseIdForStudent(f.enrollment(), f.student()).orElseThrow();
                courses.lockForEnrollment(parent).orElseThrow();
                var row = enrollments.lockForStudent(f.enrollment(), f.student(), parent).orElseThrow();
                // Probe only the enrollment lock, independently of the parent lock.
                assertBlocked(tx, () -> enrollments.lockForStudent(f.enrollment(), f.student(), parent).orElseThrow());
                assertBlocked(tx, () -> jdbcTemplate.queryForObject(
                        "select id from enrollments where id = ? for share", Long.class, f.enrollment()));
                row.cancel();
            });
            tx.executeWithoutResult(status -> {
                courses.lockForEnrollment(f.course()).orElseThrow();
                var row = enrollments.lockForStudent(f.enrollment(), f.student(), f.course()).orElseThrow();
                assertTrue(row.isCancelled());
                row.reactivate();
                entityManager.flush();
                status.setRollbackOnly();
            });
            assertTrue(enrollments.findById(f.enrollment()).orElseThrow().isCancelled());
        } finally {
            cleanup(tx, f);
        }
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

    // Commit isolated fixtures so two PostgreSQL connections can see the same rows.
    private Fixture seed() {
        String key = UUID.randomUUID().toString();
        User owner = new User("Lock", "Owner", "owner-" + key + "@example.org", "unused");
        User student = new User("Lock", "Student", "student-" + key + "@example.org", "unused");
        entityManager.persist(owner);
        entityManager.persist(student);
        Course course = new Course(owner, key, "Enrollment lock test");
        course.setStatus(PUBLISHED);
        entityManager.persist(course);
        Enrollment enrollment = new Enrollment(student, course);
        entityManager.persist(enrollment);
        return new Fixture(owner.getId(), student.getId(), course.getId(), enrollment.getId());
    }

    private void cleanup(TransactionTemplate tx, Fixture f) {
        tx.executeWithoutResult(status -> {
            jdbcTemplate.update("delete from enrollments where id = ? and student_id = ? and course_id = ?",
                    f.enrollment(), f.student(), f.course());
            jdbcTemplate.update("delete from courses where id = ? and instructor_id = ?", f.course(), f.owner());
            jdbcTemplate.update("delete from users where id in (?, ?)", f.student(), f.owner());
        });
    }
}
