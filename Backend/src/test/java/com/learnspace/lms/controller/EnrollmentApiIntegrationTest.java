package com.learnspace.lms.controller;

import com.jayway.jsonpath.JsonPath;
import com.learnspace.lms.entity.*;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.repository.RoleRepository;
import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.security.JwtService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import org.postgresql.util.PSQLException;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=false",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("test")
@Transactional
class EnrollmentApiIntegrationTest {

    private static final String ROOT = "/api/v1/courses";
    private static final String CHILD = "{\"title\":\"Intro\",\"sortOrder\":1}";
    private final String key = "T" + UUID.randomUUID();
    @Autowired WebApplicationContext context;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired RoleRepository roles;
    @Autowired JwtService jwt;
    @Autowired PlatformTransactionManager transactions;
    private MockMvc mvc;
    private User owner;
    private User student;
    private Course course;
    private String path;
    private static final String HISTORY = "/api/v1/enrollments/my";
    private static final String ADMIN_LIST = "/api/v1/admin/enrollments";
    private String teacherToken;
    private String studentToken;

    @BeforeEach
    void setUp() {
        assertEquals("learnspace_lms_test", jdbc.queryForObject("select current_database()", String.class));
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = account(INSTRUCTOR);
        student = account(STUDENT);
        course = new Course(owner, key, "Literal %_ " + key);
        course.setStatus(PUBLISHED);
        em.persist(course);
        path = ROOT + "/" + course.getId();
        teacherToken = token(owner, INSTRUCTOR);
        studentToken = token(student, STUDENT);
    }

    private User account(RoleName role) {
        User user = new User("Integration", "Test", UUID.randomUUID() + "@example.org", "unused");
        em.persist(user);
        em.persist(new UserRole(user, roles.findByName(role).orElseThrow()));
        return user;
    }

    private String token(User user, RoleName role) {
        return "Bearer " + jwt.generateAccessToken(new CustomUserDetails(user, Set.of(role)));
    }

    private ResultActions send(String bearer, MockHttpServletRequestBuilder request) throws Exception {
        em.flush();
        em.clear();
        return mvc.perform(request.header("Authorization", bearer))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"duplicate", "archive", "reactivate"})
    void competingRequestsSerializeOnCourse(String scenario) throws Exception {
        boolean duplicate = scenario.equals("duplicate");
        boolean reactivate = scenario.equals("reactivate");
        String studentPath = path + "/enroll";
        if (reactivate) {
            Enrollment existing = new Enrollment(student, course);
            existing.cancel();
            em.persist(existing);
            studentPath = detail(existing) + "/reactivate";
        }
        String target = studentPath;
        // The HTTP workers need independent transactions and visible test fixtures.
        TestTransaction.flagForCommit();
        TestTransaction.end();
        try (var workers = Executors.newFixedThreadPool(2)) {
            var gate = new CyclicBarrier(2);
            var first = workers.submit(() -> compete(gate, target, studentToken));
            var second = workers.submit(() -> compete(gate, duplicate ? target : path + "/archive",
                    duplicate ? studentToken : teacherToken));
            int a = first.get(30, TimeUnit.SECONDS);
            int b = second.get(30, TimeUnit.SECONDS);
            if (duplicate) {
                assertTrue((a == 201 && b == 409) || (a == 409 && b == 201), a + "/" + b);
            } else {
                assertEquals(200, b);
                assertTrue(reactivate ? a == 200 || a == 409 : a == 201 || a == 404, "status " + a);
                assertEquals("ARCHIVED", jdbc.queryForObject("select status from courses where id=?",
                        String.class, course.getId()));
            }
            var states = jdbc.queryForList("select status from enrollments where course_id=? and student_id=?",
                    String.class, course.getId(), student.getId());
            if (a == 404) {
                assertTrue(states.isEmpty());
            } else {
                assertEquals(java.util.List.of(reactivate && a == 409 ? "CANCELLED" : "ACTIVE"), states);
            }
        } finally {
            new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                jdbc.update("delete from enrollments where course_id=? and student_id=?", course.getId(), student.getId());
                jdbc.update("delete from courses where id=? and instructor_id=?", course.getId(), owner.getId());
                jdbc.update("delete from user_roles where user_id in (?,?)", owner.getId(), student.getId());
                jdbc.update("delete from users where id in (?,?)", owner.getId(), student.getId());
            });
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void progressWaitsForCancellationOutcome(boolean commitCancellation) throws Exception {
        Module module = new Module(course, "Module", 1);
        em.persist(module);
        Lesson lesson = new Lesson(module, "Lesson", 1);
        lesson.setPublished(true);
        em.persist(lesson);
        Enrollment enrollment = new Enrollment(student, course);
        em.persist(enrollment);
        TestTransaction.flagForCommit();
        TestTransaction.end();

        var tx = new TransactionTemplate(transactions);
        try (var worker = Executors.newSingleThreadExecutor()) {
            TestTransaction.start();
            var writerPid = new CompletableFuture<Integer>();
            java.util.concurrent.Future<Integer> insert;
            try {
                send(studentToken, post(detail(enrollment) + "/cancel")).andExpect(status().isOk());
                insert = worker.submit(() -> tx.execute(state -> {
                    jdbc.execute("set local lock_timeout = '15s'");
                    writerPid.complete(jdbc.queryForObject("select pg_backend_pid()", Integer.class));
                    return jdbc.update("""
                            insert into lesson_progress
                                (student_id, lesson_id, course_id, is_completed, last_accessed_at)
                            values (?, ?, ?, false, current_timestamp)
                            """, student.getId(), lesson.getId(), course.getId());
                }));
                int pid = writerPid.get(5, TimeUnit.SECONDS);
                // Require actual lock contention before releasing the cancellation transaction.
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (!jdbc.queryForObject("select pg_backend_pid() = any(pg_blocking_pids(?))",
                        Boolean.class, pid)) {
                    if (insert.isDone() || System.nanoTime() >= deadline) {
                        fail("Progress insert did not wait for cancellation");
                    }
                    Thread.sleep(20);
                }
                if (commitCancellation) {
                    TestTransaction.flagForCommit();
                }
            } finally {
                TestTransaction.end();
            }

            if (commitCancellation) {
                var failure = assertThrows(ExecutionException.class, () -> insert.get(10, TimeUnit.SECONDS));
                var violation = assertInstanceOf(DataIntegrityViolationException.class, failure.getCause());
                var sql = assertInstanceOf(PSQLException.class, violation.getMostSpecificCause());
                assertEquals("23514", sql.getSQLState());
                assertNotNull(sql.getServerErrorMessage());
                assertEquals("chk_lesson_progress_active_enrollment", sql.getServerErrorMessage().getConstraint());
            } else {
                assertEquals(1, insert.get(10, TimeUnit.SECONDS));
            }
            assertEquals(commitCancellation ? "CANCELLED" : "ACTIVE", jdbc.queryForObject(
                    "select status from enrollments where id=?", String.class, enrollment.getId()));
            assertEquals(commitCancellation ? 0 : 1, jdbc.queryForObject(
                    "select count(*) from lesson_progress where student_id=? and lesson_id=?",
                    Integer.class, student.getId(), lesson.getId()));
        } finally {
            tx.executeWithoutResult(state -> {
                jdbc.update("delete from lesson_progress where lesson_id=? and student_id=?", lesson.getId(), student.getId());
                jdbc.update("delete from lessons where id=?", lesson.getId());
                jdbc.update("delete from modules where id=?", module.getId());
                jdbc.update("delete from enrollments where id=?", enrollment.getId());
                jdbc.update("delete from courses where id=?", course.getId());
                jdbc.update("delete from user_roles where user_id in (?,?)", owner.getId(), student.getId());
                jdbc.update("delete from users where id in (?,?)", owner.getId(), student.getId());
            });
        }
    }

    private int compete(CyclicBarrier gate, String url, String bearer) throws Exception {
        gate.await(10, TimeUnit.SECONDS);
        return mvc.perform(post(url).header("Authorization", bearer)).andReturn().getResponse().getStatus();
    }

    private ResultActions readLesson(String url) throws Exception {
        em.flush();
        em.clear();
        return mvc.perform(get(url).header("Authorization", studentToken))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    private String detail(Enrollment record) {
        return "/api/v1/enrollments/" + record.getId();
    }

    @Test
    void allowedFrontendCanReadCreatedLocation() throws Exception {
        String origin = "http://localhost:5173";
        send(studentToken, post(path + "/enroll").header("Origin", origin))
                .andExpect(status().isCreated())
                .andExpect(header().string("Access-Control-Allow-Origin", origin))
                .andExpect(header().string("Access-Control-Expose-Headers",
                        org.hamcrest.Matchers.containsString("Location")))
                .andExpect(header().exists("Location"));
    }

    @Test
    void lifecyclePreservesIdentityAndAcademicWork() throws Exception {
        Module module = new Module(course, "Module", 1);
        em.persist(module);
        Lesson lesson = new Lesson(module, "Lesson", 1);
        lesson.setPublished(true);
        em.persist(lesson);
        Assignment assignment = new Assignment(course, "Work", Instant.now().plusSeconds(86400), BigDecimal.TEN);
        em.persist(assignment);
        String content = path + "/modules/" + module.getId() + "/lessons/" + lesson.getId();
        var response = send(studentToken, post(path + "/enroll")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.student").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.completedAt").hasJsonPath())
                .andReturn().getResponse();
        long id = JsonPath.<Number>read(response.getContentAsString(), "$.id").longValue();
        String url = "/api/v1/enrollments/" + id;
        assertEquals(url, response.getHeader("Location"));
        String createdAt = JsonPath.read(response.getContentAsString(), "$.enrolledAt");
        send(studentToken, get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolledAt").value(createdAt));
        var progress = new LessonProgress(student, lesson);
        em.persist(progress);
        var submission = new Submission(assignment, student, "Answer", null);
        em.persist(submission);
        em.flush();
        var grade = new Grade(submission, owner, BigDecimal.ONE, "Feedback");
        em.persist(grade);
        readLesson(content).andExpect(status().isOk());
        var original = em.find(Enrollment.class, id).getEnrolledAt();
        assertEquals(Instant.parse(createdAt), original);
        send(studentToken, post(url + "/cancel")).andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolledAt").value(createdAt))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        readLesson(content).andExpect(status().isNotFound());
        send(studentToken, get(path + "/enrollment")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        send(studentToken, post(path + "/enroll")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_ENROLLMENT"));
        send(studentToken, post(url + "/cancel")).andExpect(status().isConflict());
        send(studentToken, post(url + "/reactivate")).andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolledAt").value(createdAt))
                .andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.status").value("ACTIVE"));
        send(studentToken, post(url + "/reactivate")).andExpect(status().isConflict());
        readLesson(content).andExpect(status().isOk());
        em.clear();
        assertEquals(original, em.find(Enrollment.class, id).getEnrolledAt());
        assertNotNull(em.find(LessonProgress.class, progress.getId()));
        assertNotNull(em.find(Submission.class, submission.getId()));
        assertNotNull(em.find(Grade.class, grade.getId()));
    }

    @Test
    void scopesDetailsRostersAndAdminFilters() throws Exception {
        var record = new Enrollment(student, course);
        em.persist(record);
        var other = token(account(STUDENT), STUDENT);
        var admin = token(account(ADMIN), ADMIN);
        var outsider = token(account(INSTRUCTOR), INSTRUCTOR);
        em.persist(new Enrollment(account(STUDENT), course));
        send(other, get(detail(record))).andExpect(status().isNotFound());
        send(other, post(detail(record) + "/cancel")).andExpect(status().isNotFound());
        send(other, get(path + "/enrollment")).andExpect(status().isNotFound());
        send(outsider, get(path + "/enrollments")).andExpect(status().isNotFound());
        send(outsider, get(detail(record))).andExpect(status().isNotFound());
        send(studentToken, get(detail(record))).andExpect(status().isOk())
                .andExpect(jsonPath("$.student").doesNotHaveJsonPath());
        send(teacherToken, get(detail(record))).andExpect(status().isOk())
                .andExpect(jsonPath("$.student.id").value(student.getId()))
                .andExpect(jsonPath("$.student.email").doesNotHaveJsonPath());
        send(teacherToken, get(path + "/enrollments").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));
        send(admin, get(ADMIN_LIST).param("studentId", student.getId().toString())
                .param("courseId", course.getId().toString()).param("instructorId", owner.getId().toString())
                .param("status", "ACTIVE").param("search", " %_ "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].student.id").value(student.getId()));
        send(admin, post(detail(record) + "/cancel")).andExpect(status().isForbidden());
        send(token(student, ADMIN), get(ADMIN_LIST)).andExpect(status().isForbidden());
    }

    @Test
    void historyExcludesDraftsAndPreservesArchivedRecords() throws Exception {
        course.setStatus(ARCHIVED);
        var record = new Enrollment(student, course);
        record.cancel();
        em.persist(record);
        var draft = new Course(owner, "D" + key, "Draft");
        em.persist(draft);
        em.persist(new Enrollment(student, draft));
        send(studentToken, get(HISTORY).param("sortBy", "completedAt").param("sortDirection", "desc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(record.getId()))
                .andExpect(jsonPath("$.content[0].student").doesNotHaveJsonPath());
        send(studentToken, get(HISTORY).param("search", "missing%_"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        send(studentToken, post(detail(record) + "/reactivate")).andExpect(status().isConflict());
        send(studentToken, post(path + "/enroll")).andExpect(status().isNotFound());
        send(studentToken, get(ROOT + "/" + draft.getId() + "/enrollment")).andExpect(status().isNotFound());
    }

    @Test
    void completedIsTerminal() throws Exception {
        var record = new Enrollment(student, course);
        record.complete();
        em.persist(record);
        for (String op : Set.of("cancel", "reactivate")) {
            send(studentToken, post(detail(record) + "/" + op)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INVALID_RESOURCE_STATE"));
        }
        send(studentToken, get(detail(record))).andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void dualRoleCannotEnrollInOwnCourse() throws Exception {
        em.persist(new UserRole(owner, roles.findByName(STUDENT).orElseThrow()));
        send(teacherToken, post(path + "/enroll")).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/enrollments/my", "/enrollments/1", "/courses/1/enrollments",
            "/admin/enrollments", "/courses/1/enrollment", "/courses/1/enroll",
            "/enrollments/1/cancel", "/enrollments/1/reactivate"})
    void rejectsMissingAndInvalidTokens(String route) throws Exception {
        String url = "/api/v1" + route;
        boolean write = route.endsWith("/enroll") || route.endsWith("/cancel") || route.endsWith("/reactivate");
        mvc.perform(write ? post(url) : get(url)).andExpect(status().isUnauthorized());
        send(studentToken + "invalid", write ? post(url) : get(url)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidRequestsCannotInsertRows() throws Exception {
        send(studentToken, post(path + "/enroll").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        send(studentToken, post(path + "/enroll").param("studentId", owner.getId().toString()))
                .andExpect(status().isBadRequest());
        send(studentToken, get(HISTORY).param("page", "2147483647").param("size", "2"))
                .andExpect(status().isBadRequest());
        send(studentToken, get(path + "/enrollment")).andExpect(status().isNotFound());
    }
}
