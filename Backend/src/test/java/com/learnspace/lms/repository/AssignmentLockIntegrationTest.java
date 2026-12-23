package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Assignment;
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

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import static com.learnspace.lms.enums.CourseStatus.PUBLISHED;
import static org.junit.jupiter.api.Assertions.*;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AssignmentLockIntegrationTest extends AbstractRepositoryIntegrationTest {

    @Autowired PlatformTransactionManager transactions;
    @Autowired CourseRepository courses;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;

    private record Fixture(long owner, long student, long course, long enrollment, long assignment) {}

    @Test
    void lockRequiresTransaction() {
        assertThrows(IllegalTransactionStateException.class, assignments::lockGradeValidationGuard);
        assertThrows(IllegalTransactionStateException.class, () -> assignments.lockAssignment(1L, 2L));
    }

    @Test
    void courseScopedLockBlocksWritersAndReleasesOnRollback() {
        var tx = independentTransaction();
        var f = tx.execute(status -> seed());
        try {
            tx.executeWithoutResult(status -> {
                courses.lockOwnedCourse(f.course(), f.owner()).orElseThrow();
                assertEquals(1, assignments.lockGradeValidationGuard());
                assertTrue(assignments.lockAssignment(-1L, f.assignment()).isEmpty());
                var row = assignments.lockAssignment(f.course(), f.assignment()).orElseThrow();
                assertBlocked(tx, () -> assignments.lockAssignment(f.course(), f.assignment()).orElseThrow());
                row.setTitle("Rolled back");
                entityManager.flush();
                status.setRollbackOnly();
            });
            tx.executeWithoutResult(status -> {
                courses.lockOwnedCourse(f.course(), f.owner()).orElseThrow();
                assignments.lockGradeValidationGuard();
                var row = assignments.lockAssignment(f.course(), f.assignment()).orElseThrow();
                assertEquals("Original", row.getTitle());
            });
        } finally {
            cleanup(tx, f);
        }
    }

    @Test
    void guardBlocksSubmissionTriggerAndReleasesOnRollbackWithoutAdvancingRevision() {
        var tx = independentTransaction();
        var f = tx.execute(status -> seed());
        try {
            tx.executeWithoutResult(status -> {
                assertEquals(1, assignments.lockGradeValidationGuard());
                long revision = jdbcTemplate.queryForObject(
                        "select revision from grade_validation_guard where id=1", Long.class);
                assertBlocked(tx, () -> insertSubmission(f));
                assertEquals(revision, jdbcTemplate.queryForObject(
                        "select revision from grade_validation_guard where id=1", Long.class));
                status.setRollbackOnly();
            });
            tx.executeWithoutResult(status -> insertSubmission(f));
            assertTrue(submissions.existsByAssignment_Id(f.assignment()));
        } finally {
            cleanup(tx, f);
        }
    }

    @Test
    void assignmentLockAloneBlocksNewSubmissionUntilCommit() {
        var tx = independentTransaction();
        var f = tx.execute(status -> seed());
        try {
            tx.executeWithoutResult(status -> {
                // Isolate the child lock from the course lock and any write triggers.
                assignments.lockAssignment(f.course(), f.assignment()).orElseThrow();
                assertFalse(submissions.existsByAssignment_Id(f.assignment()));
                assertBlocked(tx, () -> insertSubmission(f));
            });
            tx.executeWithoutResult(status -> insertSubmission(f));
            assertTrue(submissions.existsByAssignment_Id(f.assignment()));
        } finally {
            cleanup(tx, f);
        }
    }

    private void insertSubmission(Fixture f) {
        jdbcTemplate.update("""
                insert into submissions (assignment_id, student_id, course_id, submission_text, submitted_at)
                values (?, ?, ?, 'Work', current_timestamp)
                """, f.assignment(), f.student(), f.course());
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
        Course course = new Course(owner, key, "Assignment lock test");
        course.setStatus(PUBLISHED);
        entityManager.persist(course);
        Enrollment enrollment = new Enrollment(student, course);
        entityManager.persist(enrollment);
        Assignment assignment = new Assignment(course, "Original", Instant.now().plusSeconds(3600), BigDecimal.TEN);
        assignment.setPublished(true);
        entityManager.persist(assignment);
        return new Fixture(owner.getId(), student.getId(), course.getId(), enrollment.getId(), assignment.getId());
    }

    private void cleanup(TransactionTemplate tx, Fixture f) {
        tx.executeWithoutResult(status -> {
            jdbcTemplate.update("delete from submissions where assignment_id = ? and student_id = ?",
                    f.assignment(), f.student());
            jdbcTemplate.update("delete from assignments where id = ? and course_id = ?", f.assignment(), f.course());
            jdbcTemplate.update("delete from enrollments where id = ? and student_id = ? and course_id = ?",
                    f.enrollment(), f.student(), f.course());
            jdbcTemplate.update("delete from courses where id = ? and instructor_id = ?", f.course(), f.owner());
            jdbcTemplate.update("delete from users where id in (?, ?)", f.student(), f.owner());
        });
    }
}
