package com.learnspace.lms.service;

import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.InvalidResourceStateException;
import com.learnspace.lms.security.CustomUserDetails;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("test")
class LessonLockIntegrationTest {

    @Autowired PlatformTransactionManager transactions;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired LessonService service;

    record Fixture(User owner, Long course, Long module, Long first, Long second) {}

    @Test
    void parentLockPreventsConcurrentRemovalOfLastPublishedLesson() {
        assertEquals("learnspace_lms_test", jdbc.queryForObject("select current_database()", String.class));
        TransactionTemplate tx = new TransactionTemplate(transactions);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        tx.setTimeout(15);

        // Both connections must be able to see the fixture before competing for its lock.
        Fixture f = tx.execute(status -> createFixture());
        try {
            var principal = new CustomUserDetails(f.owner(), Set.of(RoleName.INSTRUCTOR));
            principal.eraseCredentials();
            SecurityContextHolder.getContext().setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));

            tx.executeWithoutResult(outer -> {
                service.unpublishLesson(f.course(), f.module(), f.first());
                // A second physical transaction must time out before it can delete the other lesson.
                assertThrows(CannotAcquireLockException.class, () -> tx.executeWithoutResult(inner -> {
                    jdbc.execute("set local lock_timeout = '500ms'");
                    service.deleteLesson(f.course(), f.module(), f.second());
                    inner.setRollbackOnly();
                }));
            });

            assertThrows(InvalidResourceStateException.class,
                    () -> service.deleteLesson(f.course(), f.module(), f.second()));
            assertEquals(1L, jdbc.queryForObject(
                    "select count(*) from lessons where course_id = ? and is_published", Long.class, f.course()));
            assertEquals(2L, jdbc.queryForObject(
                    "select count(*) from lessons where course_id = ?", Long.class, f.course()));
        } finally {
            SecurityContextHolder.clearContext();
            tx.executeWithoutResult(status -> {
                jdbc.update("delete from lessons where course_id = ? and id in (?, ?)", f.course(), f.first(), f.second());
                jdbc.update("delete from modules where id = ? and course_id = ?", f.module(), f.course());
                jdbc.update("delete from courses where id = ? and instructor_id = ?", f.course(), f.owner().getId());
                jdbc.update("delete from users where id = ? and email = ?", f.owner().getId(), f.owner().getEmail());
            });
        }
    }

    private Fixture createFixture() {
        String key = UUID.randomUUID().toString();
        User owner = new User("Lock", "Test", key + "@example.org", "unused");
        em.persist(owner);
        Course course = new Course(owner, key, "Lock test");
        course.setStatus(CourseStatus.PUBLISHED);
        em.persist(course);
        Module module = new Module(course, "Module", 1);
        em.persist(module);
        Lesson first = new Lesson(module, "First", 1);
        Lesson second = new Lesson(module, "Second", 2);
        first.setPublished(true);
        second.setPublished(true);
        em.persist(first);
        em.persist(second);
        return new Fixture(owner, course.getId(), module.getId(), first.getId(), second.getId());
    }
}
