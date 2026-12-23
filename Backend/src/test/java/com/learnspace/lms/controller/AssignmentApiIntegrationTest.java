package com.learnspace.lms.controller;

import com.jayway.jsonpath.JsonPath;
import com.learnspace.lms.entity.*;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.repository.RoleRepository;
import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.security.JwtService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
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
class AssignmentApiIntegrationTest {

    private static final String ROOT = "/api/v1/courses";
    private final String key = "T" + UUID.randomUUID();
    @Autowired WebApplicationContext context;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired RoleRepository roles;
    @Autowired JwtService jwt;
    @Autowired PlatformTransactionManager transactions;
    @Autowired Clock clock;
    private MockMvc mvc;
    private User owner;
    private User student;
    private Course course;
    private String path;
    private static final String MY = "/api/v1/assignments/my";
    private static final String UPCOMING = "/api/v1/assignments/upcoming";
    private static final String ADMIN_LIST = "/api/v1/admin/assignments";
    private static final Instant NOW = Instant.parse("2030-01-01T12:00:00.123456Z");
    private static final Instant FUTURE = NOW.plusSeconds(3600);
    @Autowired JwtEncoder encoder;
    private Enrollment enrollment;
    private String teacherToken;
    private String studentToken;

    @TestConfiguration(proxyBeanMethods = false)
    static class TimeConfig {
        @Bean @Primary Clock testClock() { return mock(Clock.class); }
    }

    @BeforeEach
    void setUp() {
        doReturn(NOW).when(clock).instant();
        assertEquals("learnspace_lms_test", jdbc.queryForObject("select current_database()", String.class));
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = account(INSTRUCTOR);
        student = account(STUDENT);
        course = new Course(owner, key, "Assignment " + key);
        course.setStatus(PUBLISHED);
        em.persist(course);
        path = ROOT + "/" + course.getId() + "/assignments";
        enrollment = new Enrollment(student, course);
        em.persist(enrollment);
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

    private Assignment assignment(String title, Instant due, boolean published) {
        var assignment = new Assignment(course, title, due, BigDecimal.TEN);
        assignment.setPublished(published);
        em.persist(assignment);
        return assignment;
    }

    private String detail(Assignment assignment) {
        return path + "/" + assignment.getId();
    }

    private ResultActions edit(String url, String json) throws Exception {
        return send(teacherToken, patch(url).contentType(APPLICATION_JSON).content(json));
    }

    private static String deadline(Instant due) {
        return "{\"dueAt\":\"" + due + "\"}";
    }

    @Test
    void instructorLifecyclePersistsAcrossFlushesAndConcealsDrafts() throws Exception {
        String body = """
                {"title":"  Project  ","description":"Brief","instructions":"Work","dueAt":"%s","maxMarks":25.50}
                """.formatted(FUTURE);
        var created = send(teacherToken, post(path).contentType(APPLICATION_JSON)
                .header("Origin", "http://localhost:5173").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.title").value("Project")).andExpect(jsonPath("$.maxMarks").value(25.50))
                .andExpect(header().string("Access-Control-Expose-Headers", org.hamcrest.Matchers.containsString("Location")))
                .andReturn().getResponse();
        Number id = JsonPath.read(created.getContentAsString(), "$.id");
        String url = path + "/" + id;
        assertEquals(url, created.getHeader("Location"));
        send(studentToken, get(url)).andExpect(status().isNotFound());
        send(studentToken, get(path).param("status", "DRAFT")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        edit(url, "{\"description\":null,\"maxMarks\":99999.99}").andExpect(status().isOk())
                .andExpect(jsonPath("$.instructions").value("Work")).andExpect(jsonPath("$.description").isEmpty());
        send(teacherToken, post(url + "/publish")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));
        send(studentToken, get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.maxMarks").value(99999.99))
                .andExpect(jsonPath("$.description").hasJsonPath()).andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.instructions").value("Work"));
        send(teacherToken, post(url + "/publish")).andExpect(status().isConflict());
        send(teacherToken, delete(url)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_RESOURCE_STATE"));
        send(teacherToken, post(url + "/unpublish")).andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(false));
        send(teacherToken, post(url + "/unpublish")).andExpect(status().isConflict());
        send(teacherToken, delete(url)).andExpect(status().isNoContent()).andExpect(content().string(""));
        send(teacherToken, get(url)).andExpect(status().isNotFound());
        assertNull(em.find(Assignment.class, id.longValue()));
    }

    @Test
    void exactDeadlineAndHalfOpenBoundsAgreeWithMappedState() throws Exception {
        assignment("Before", NOW.minusNanos(1000), true);
        var exact = assignment("Exact", NOW, true);
        var next = assignment("Next", NOW.plusNanos(1000), true);
        assignment("Hidden", FUTURE, false);
        send(studentToken, get(MY).param("status", "CLOSED").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Before"));
        send(studentToken, get(path).param("dueFrom", NOW.toString()).param("dueTo", next.getDueAt().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("CLOSED"))
                .andExpect(jsonPath("$.content[0].title").value("Exact"));
        send(studentToken, get(UPCOMING)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].status").value("OPEN"))
                .andExpect(jsonPath("$.content[0].id").value(next.getId()));
        edit(detail(exact), deadline(NOW)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("dueAt"));
        edit(detail(exact), deadline(FUTURE)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"));
        send(studentToken, get(UPCOMING)).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void scopedFiltersAndStableTiesDoNotExposeHiddenTotals() throws Exception {
        var first = assignment("A%_", FUTURE, true);
        var second = assignment("B%_", FUTURE, true);
        assignment("C%_", FUTURE, false);
        assignment("Dxy", FUTURE, true);
        var admin = token(account(ADMIN), ADMIN);
        for (int page = 0; page < 3; page++) {
            var result = send(studentToken, get(MY).param("size", "1").param("page", Integer.toString(page))
                    .param("search", " %_ ").param("sortDirection", "desc"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
            if (page == 2) {
                result.andExpect(jsonPath("$.content").isEmpty());
            } else {
                result.andExpect(jsonPath("$.content[0].id").value(page == 0 ? second.getId() : first.getId()))
                        .andExpect(jsonPath("$.content[0].description").doesNotHaveJsonPath())
                        .andExpect(jsonPath("$.content[0].instructions").doesNotHaveJsonPath());
            }
        }
        send(admin, get(ADMIN_LIST).param("courseId", course.getId().toString())
                .param("instructorId", owner.getId().toString()).param("status", "DRAFT"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        send(admin, get(ADMIN_LIST).param("courseId", course.getId().toString())
                .param("instructorId", student.getId().toString())).andExpect(jsonPath("$.totalElements").value(0));
        send(teacherToken, get(path)).andExpect(jsonPath("$.totalElements").value(4));
    }

    @ParameterizedTest
    @CsvSource({"POST,/courses/1/assignments", "GET,/courses/1/assignments", "GET,/courses/1/assignments/2",
            "PATCH,/courses/1/assignments/2", "DELETE,/courses/1/assignments/2",
            "POST,/courses/1/assignments/2/publish", "POST,/courses/1/assignments/2/unpublish",
            "GET,/assignments/my", "GET,/assignments/upcoming", "GET,/admin/assignments"})
    void authenticationRequired(String method, String route) throws Exception {
        var verb = org.springframework.http.HttpMethod.valueOf(method);
        var claims = JwtClaimsSet.builder().issuer("learnspace-lms-test").audience(List.of("learnspace-api-test"))
                .subject(student.getId().toString()).claim("roles", List.of("STUDENT"))
                .issuedAt(Instant.now().minusSeconds(3600)).expiresAt(Instant.now().minusSeconds(1800)).build();
        String expired = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        String url = "/api/v1" + route;
        mvc.perform(request(verb, url)).andExpect(status().isUnauthorized());
        for (String token : List.of("Bearer invalid", "Bearer " + expired)) {
            send(token, request(verb, url)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Test
    void currentDatabaseRolesAndParentScopeControlDisclosure() throws Exception {
        var draft = assignment("Private", FUTURE, false);
        var other = new Course(owner, "X" + key, "Other");
        em.persist(other);
        String url = detail(draft);
        String foreign = token(account(INSTRUCTOR), INSTRUCTOR);
        String stranger = token(account(STUDENT), STUDENT);
        Role admin = roles.findByName(ADMIN).orElseThrow();
        em.persist(new UserRole(student, admin));
        send(studentToken, get(url)).andExpect(status().isOk());
        send(studentToken, get(MY)).andExpect(jsonPath("$.totalElements").value(0));
        send(studentToken, delete(url)).andExpect(status().isForbidden());
        jdbc.update("delete from user_roles where user_id=? and role_id=?", student.getId(), admin.getId());
        send(studentToken, get(url)).andExpect(status().isNotFound());
        send(studentToken, get(ADMIN_LIST)).andExpect(status().isForbidden());
        send(foreign, get(url)).andExpect(status().isNotFound());
        send(foreign, delete(url)).andExpect(status().isNotFound());
        send(stranger, get(path)).andExpect(status().isNotFound());
        String wrong = ROOT + "/" + other.getId() + "/assignments/" + draft.getId();
        send(teacherToken, get(wrong)).andExpect(status().isNotFound());
        send(teacherToken, post(wrong + "/publish")).andExpect(status().isNotFound());
        send(teacherToken, get(url)).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"completed", "archived", "cancelled", "draft"})
    void historyAndUpcomingUseDifferentEligibility(String scenario) throws Exception {
        var work = assignment("Visible", FUTURE, true);
        switch (scenario) {
            case "completed" -> enrollment.complete();
            case "archived" -> course.setStatus(ARCHIVED);
            case "cancelled" -> enrollment.cancel();
            case "draft" -> course.setStatus(DRAFT);
        }
        boolean visible = scenario.equals("completed") || scenario.equals("archived");
        send(studentToken, get(detail(work))).andExpect(status().is(visible ? 200 : 404));
        send(studentToken, get(MY)).andExpect(jsonPath("$.totalElements").value(visible ? 1 : 0));
        send(studentToken, get(UPCOMING)).andExpect(jsonPath("$.totalElements").value(0));
        if (scenario.equals("archived")) {
            edit(detail(work), deadline(FUTURE.plusSeconds(10))).andExpect(status().isConflict());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void protectsSubmittedWorkAfterCancellationAndPreservesAcademicRecords(boolean graded) throws Exception {
        Assignment work = assignment("Protected", FUTURE, true);
        var submission = new Submission(work, student, "Private work", null);
        em.persist(submission);
        if (graded) {
            em.persist(new Grade(submission, owner, BigDecimal.TEN, "Private feedback"));
        }
        var before = jdbc.queryForMap("select * from submissions where id=?", submission.getId());
        var grades = jdbc.queryForList("select * from grades where submission_id=?", submission.getId());
        String url = detail(work);
        send(studentToken, get(UPCOMING)).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].submission").doesNotHaveJsonPath());
        em.find(Enrollment.class, enrollment.getId()).cancel();
        send(studentToken, get(url)).andExpect(status().isNotFound());
        for (String patch : List.of("{\"maxMarks\":9}", deadline(FUTURE.minusSeconds(1)),
                "{\"title\":\"Edited\",\"dueAt\":\"" + FUTURE.plusSeconds(20) + "\"}")) {
            edit(url, patch).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("RESOURCE_CONFLICT"));
        }
        send(teacherToken, post(url + "/unpublish")).andExpect(status().isConflict());
        var unchanged = em.find(Assignment.class, work.getId());
        assertEquals("Protected", unchanged.getTitle());
        assertEquals(FUTURE, unchanged.getDueAt());
        assertTrue(unchanged.isPublished());
        edit(url, deadline(FUTURE.plusSeconds(60))).andExpect(status().isOk());
        send(teacherToken, get(url)).andExpect(jsonPath("$.dueAt").value(FUTURE.plusSeconds(60).toString()));
        assertEquals(before, jdbc.queryForMap("select * from submissions where id=?", submission.getId()));
        assertEquals(grades, jdbc.queryForList("select * from grades where submission_id=?", submission.getId()));
    }

    @Test
    void invalidInputsCannotPartiallyChangePersistedData() throws Exception {
        var draft = assignment("Original", NOW, false);
        String url = detail(draft);
        for (String value : List.of("0", "1.000", "1e1", "\"25\"", "NaN", "100000")) {
            edit(url, "{\"title\":\"Edited\",\"maxMarks\":" + value + "}").andExpect(status().isBadRequest());
        }
        edit(url, "{\"title\":\"A\",\"title\":\"B\"}").andExpect(status().isBadRequest());
        edit(url, "{\"published\":true}").andExpect(status().isBadRequest());
        send(teacherToken, post(url + "/publish")).andExpect(status().isConflict());
        send(teacherToken, delete(url).content(" ")).andExpect(status().isBadRequest());
        send(studentToken, get(MY).param("size", "1", "1")).andExpect(status().isBadRequest());
        send(studentToken, get(UPCOMING).param("page", "2147483647")).andExpect(status().isBadRequest());
        send(teacherToken, get(url)).andExpect(jsonPath("$.title").value("Original"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\\u0001", "\\u0001\\u001f", "A\\u007fB", "A\\u000bB"})
    void controlCharactersFailBeforePersistenceOnCreateAndPatch(String title) throws Exception {
        var work = assignment("Original", FUTURE, false);
        var body = """
                {"title":"%s","dueAt":"%s","maxMarks":10}
                """.formatted(title, FUTURE);
        for (var request : List.of(post(path), patch(detail(work)))) {
            send(teacherToken, request.contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("title"));
        }
        assertEquals("Original", jdbc.queryForObject("select title from assignments where course_id=?",
                String.class, course.getId()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"create", "update", "publish", "submission"})
    void guardWaitPrecedesDeadlineAndAssignmentRowLock(String scenario) throws Exception {
        boolean submission = scenario.equals("submission");
        var work = assignment("Initial", submission ? FUTURE : NOW.plusSeconds(1), submission);
        String url = detail(work);
        var request = switch (scenario) {
            case "create" -> post(path).contentType(APPLICATION_JSON).content("""
                    {"title":"Late","dueAt":"%s","maxMarks":10}
                    """.formatted(FUTURE));
            case "update" -> patch(url).contentType(APPLICATION_JSON).content(deadline(FUTURE));
            case "publish" -> post(url + "/publish");
            case "submission" -> patch(url).contentType(APPLICATION_JSON).content("{\"maxMarks\":5}");
            default -> throw new IllegalArgumentException(scenario);
        };
        compete(work, request, () -> {
            jdbc.queryForObject("select id from grade_validation_guard where id=1 for update", Integer.class);
        }, () -> {
            if (submission) {
                // The guard owner must still be able to complete the submission FK checks.
                jdbc.execute("set local lock_timeout = '3s'");
                jdbc.update("""
                        insert into submissions (assignment_id, student_id, course_id, submission_text, submitted_at)
                        values (?, ?, ?, 'First submission', current_timestamp)
                        """, work.getId(), student.getId(), course.getId());
            } else {
                doReturn(FUTURE).when(clock).instant();
            }
        }, code -> {
            assertEquals(submission || scenario.equals("publish") ? 409 : 400, code);
            var saved = em.find(Assignment.class, work.getId());
            assertEquals(work.getDueAt(), saved.getDueAt());
            assertEquals(submission, saved.isPublished());
            assertEquals(new BigDecimal("10.00"), saved.getMaxMarks());
            assertEquals(1, jdbc.queryForObject("select count(*) from assignments where course_id=?",
                    Integer.class, course.getId()));
            assertEquals(submission ? 1 : 0, jdbc.queryForObject(
                    "select count(*) from submissions where assignment_id=?", Integer.class, work.getId()));
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"edit", "archive", "marks", "delete"})
    void waitingWriterRechecksCommittedState(String scenario) throws Exception {
        Assignment work = assignment("Initial", FUTURE, scenario.equals("marks"));
        String url = detail(work);
        var request = switch (scenario) {
            case "edit" -> patch(url).contentType(APPLICATION_JSON).content("{\"description\":\"Second\"}");
            case "archive" -> post(url + "/publish");
            case "marks" -> patch(url).contentType(APPLICATION_JSON).content("{\"maxMarks\":5}");
            case "delete" -> delete(url);
            default -> throw new IllegalArgumentException(scenario);
        };
        compete(work, request, () -> {
            jdbc.queryForObject("select id from courses where id=? for update", Long.class, course.getId());
        }, () -> {
            if (scenario.equals("archive")) {
                em.find(Course.class, course.getId()).setStatus(ARCHIVED);
            } else {
                jdbc.queryForObject("select id from grade_validation_guard where id=1 for update", Integer.class);
                var locked = em.find(Assignment.class, work.getId(), jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
                if (scenario.equals("edit")) {
                    locked.setTitle("First");
                } else {
                    em.persist(new Submission(locked, em.find(User.class, student.getId()), "Work", null));
                }
            }
        }, code -> {
            assertEquals(scenario.equals("edit") ? 200 : 409, code);
            var saved = em.find(Assignment.class, work.getId());
            assertNotNull(saved);
            assertEquals(scenario.equals("edit") ? "First" : "Initial", saved.getTitle());
            assertEquals(scenario.equals("edit") ? "Second" : null, saved.getDescription());
            assertEquals(scenario.equals("marks"), saved.isPublished());
            assertEquals(new BigDecimal("10.00"), saved.getMaxMarks());
            assertEquals(scenario.equals("marks") || scenario.equals("delete") ? 1 : 0,
                    jdbc.queryForObject("select count(*) from submissions where assignment_id=?", Integer.class, work.getId()));
        });
    }

    private void compete(Assignment work, MockHttpServletRequestBuilder request, Runnable acquire,
                         Runnable whileBlocked, java.util.function.IntConsumer check) throws Exception {
        // Only these isolated fixtures must be committed for other connections to see them.
        TestTransaction.flagForCommit();
        TestTransaction.end();
        var tx = new TransactionTemplate(transactions);
        tx.setTimeout(20);
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<Integer> waiting = tx.execute(status -> {
                int pid = jdbc.queryForObject("select pg_backend_pid()", Integer.class);
                acquire.run();
                var response = pool.submit(() -> mvc.perform(request.header("Authorization", teacherToken))
                        .andReturn().getResponse().getStatus());
                awaitBlockedWriter(pid);
                whileBlocked.run();
                return response;
            });
            check.accept(waiting.get(20, TimeUnit.SECONDS));
        } finally {
            tx.executeWithoutResult(status -> {
                jdbc.update("delete from submissions where assignment_id=? and student_id=?", work.getId(), student.getId());
                jdbc.update("delete from assignments where id=? and course_id=?", work.getId(), course.getId());
                jdbc.update("delete from enrollments where id=?", enrollment.getId());
                jdbc.update("delete from courses where id=? and instructor_id=?", course.getId(), owner.getId());
                jdbc.update("delete from user_roles where user_id in (?,?)", owner.getId(), student.getId());
                jdbc.update("delete from users where id in (?,?)", owner.getId(), student.getId());
            });
        }
    }

    private void awaitBlockedWriter(int pid) {
        long start = System.nanoTime();
        while (System.nanoTime() - start < TimeUnit.SECONDS.toNanos(10)) {
            if (Boolean.TRUE.equals(jdbc.queryForObject("""
                    select exists (select 1 from pg_locks
                       where not granted and ? = any(pg_blocking_pids(pid)))
                    """, Boolean.class, pid))) {
                return;
            }
            java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
        }
        fail("Expected the assignment request to wait for the competing transaction");
    }
}
