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

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.junit.jupiter.params.provider.CsvSource;
import java.util.List;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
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
class LessonProgressApiIntegrationTest {

    private static final String ROOT = "/api/v1/courses";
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
    private static final String MY = "/api/v1/progress/my";
    @Autowired JwtEncoder encoder;
    private Module module;
    private Lesson first;
    private Enrollment enrollment;
    private String summary;
    private String lessonPath;
    private static final String ADMIN_LIST = "/api/v1/admin/progress";
    private String teacherToken;
    private String studentToken;

    @BeforeEach
    void setUp() {
        assertEquals("learnspace_lms_test", jdbc.queryForObject("select current_database()", String.class));
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = account(INSTRUCTOR);
        student = account(STUDENT);
        course = new Course(owner, key, "Progress " + key);
        course.setStatus(PUBLISHED);
        em.persist(course);
        path = ROOT + "/" + course.getId();
        summary = path + "/progress";
        module = new Module(course, "Module", 1);
        em.persist(module);
        first = lesson(1, true);
        lessonPath = progress(first);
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

    private Lesson lesson(int order, boolean published) {
        Lesson lesson = new Lesson(module, "Lesson " + order, order);
        lesson.setPublished(published);
        em.persist(lesson);
        return lesson;
    }

    private String progress(Lesson lesson) {
        return "/api/v1/lessons/" + lesson.getId() + "/progress";
    }

    private String curriculumPath() {
        return path + "/modules/" + module.getId() + "/lessons/" + first.getId();
    }

    private void changePublication(String action) throws Exception {
        em.flush();
        em.clear();
        mvc.perform(post(curriculumPath() + "/" + action).header("Authorization", teacherToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    private String enrollmentPath() {
        return "/api/v1/enrollments/" + enrollment.getId();
    }

    private ResultActions studentRequest(MockHttpServletRequestBuilder request) throws Exception {
        return send(studentToken, request);
    }

    private int progressCount() {
        return jdbc.queryForObject("select count(*) from lesson_progress where course_id=? and student_id=?",
                Integer.class, course.getId(), student.getId());
    }

    @ParameterizedTest
    @CsvSource({"POST,/lessons/1/progress/access", "PUT,/lessons/1/progress/complete",
            "PUT,/lessons/1/progress/incomplete", "GET,/lessons/1/progress", "GET,/courses/1/progress",
            "GET,/courses/1/progress/lessons", "GET,/courses/1/progress/resume", "GET,/progress/my",
            "GET,/courses/1/progress/students", "GET,/admin/progress"})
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
    void lifecyclePersistsExactTimesAndRetriesDoNotRecordVisits() throws Exception {
        studentRequest(get(lessonPath)).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("NOT_STARTED"))
                .andExpect(jsonPath("$.lastAccessedAt").hasJsonPath())
                .andExpect(jsonPath("$.student").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content").doesNotHaveJsonPath());
        studentRequest(put(lessonPath + "/incomplete")).andExpect(jsonPath("$.state").value("NOT_STARTED"));
        assertEquals(0, progressCount());
        studentRequest(post(lessonPath + "/access")).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("IN_PROGRESS"));
        String completed = studentRequest(put(lessonPath + "/complete")).andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true)).andReturn().getResponse().getContentAsString();
        String timestamp = JsonPath.read(completed, "$.completedAt");
        assertEquals(Instant.parse(timestamp), jdbc.queryForObject(
                "select completed_at from lesson_progress where student_id=? and lesson_id=?",
                java.sql.Timestamp.class, student.getId(), first.getId()).toInstant());
        studentRequest(get(lessonPath)).andExpect(content().json(completed));
        studentRequest(put(lessonPath + "/complete")).andExpect(content().json(completed));
        studentRequest(post(lessonPath + "/access")).andExpect(jsonPath("$.completedAt").value(timestamp));
        studentRequest(get(summary)).andExpect(jsonPath("$.progressPercent").value(100.0))
                .andExpect(jsonPath("$.enrollmentStatus").value("ACTIVE"));
        studentRequest(get(summary + "/resume")).andExpect(jsonPath("$.reason").value("ALL_COMPLETED"))
                .andExpect(jsonPath("$.lesson").hasJsonPath());
        String reversed = studentRequest(put(lessonPath + "/incomplete")).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("IN_PROGRESS")).andExpect(jsonPath("$.completedAt").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        studentRequest(put(lessonPath + "/incomplete")).andExpect(content().json(reversed));
        studentRequest(put(lessonPath + "/complete")).andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.completedAt").value(org.hamcrest.Matchers.not(timestamp)));
        assertEquals(1, progressCount());
    }

    @Test
    void curriculumOrderingRoundingResumeAndPublicationChanges() throws Exception {
        var second = lesson(2, true);
        var third = lesson(3, true);
        var hidden = lesson(4, false);
        studentRequest(get(summary + "/resume")).andExpect(jsonPath("$.reason").value("NEXT_NOT_STARTED"))
                .andExpect(jsonPath("$.lesson.lessonId").value(first.getId()));
        studentRequest(get(progress(hidden))).andExpect(status().isNotFound());
        studentRequest(put(progress(hidden) + "/complete")).andExpect(status().isNotFound());
        assertEquals(0, progressCount());
        studentRequest(post(progress(second) + "/access")).andExpect(status().isOk());
        studentRequest(post(lessonPath + "/access")).andExpect(status().isOk());
        jdbc.update("update lesson_progress set last_accessed_at=current_timestamp where student_id=?", student.getId());
        studentRequest(get(summary + "/resume")).andExpect(jsonPath("$.reason").value("LAST_IN_PROGRESS"))
                .andExpect(jsonPath("$.lesson.lessonId").value(first.getId()));
        studentRequest(put(lessonPath + "/complete")).andExpect(status().isOk());
        studentRequest(put(progress(third) + "/complete")).andExpect(status().isOk());
        studentRequest(get(summary)).andExpect(jsonPath("$.progressPercent").value(66.67))
                .andExpect(jsonPath("$.totalLessons").value(3));
        studentRequest(get(summary + "/lessons").param("state", "COMPLETED").param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].lessonId").value(third.getId()));
        changePublication("unpublish");
        studentRequest(get(summary)).andExpect(jsonPath("$.progressPercent").value(50.0));
        studentRequest(get(lessonPath)).andExpect(status().isNotFound());
        changePublication("publish");
        studentRequest(get(lessonPath)).andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void cancellationConcealsAndReactivationRestoresProgress() throws Exception {
        studentRequest(put(lessonPath + "/complete")).andExpect(status().isOk());
        studentRequest(post(enrollmentPath() + "/cancel")).andExpect(status().isOk());
        for (String url : List.of(lessonPath, summary, summary + "/resume", summary + "/lessons")) {
            studentRequest(get(url)).andExpect(status().isNotFound());
        }
        studentRequest(get(MY)).andExpect(jsonPath("$.totalElements").value(0));
        studentRequest(put(lessonPath + "/incomplete")).andExpect(status().isNotFound());
        studentRequest(post(enrollmentPath() + "/reactivate")).andExpect(status().isOk());
        studentRequest(get(lessonPath)).andExpect(jsonPath("$.completed").value(true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"archive", "completed", "draft"})
    void lifecycleChecksPrecedeNoOpWrites(String scenario) throws Exception {
        boolean draft = scenario.equals("draft");
        if (draft) {
            course.setStatus(DRAFT);
        } else if (scenario.equals("archive")) {
            course.setStatus(ARCHIVED);
        } else {
            enrollment.complete();
            lesson(2, true);
        }
        studentRequest(get(summary)).andExpect(status().is(draft ? 404 : 200));
        for (var request : List.of(put(lessonPath + "/incomplete"), put(lessonPath + "/complete"),
                post(lessonPath + "/access"))) {
            studentRequest(request).andExpect(status().is(draft ? 404 : 409))
                    .andExpect(jsonPath("$.code").value(draft ? "RESOURCE_NOT_FOUND" : "INVALID_RESOURCE_STATE"));
        }
        assertEquals(0, progressCount());
        if (scenario.equals("completed")) {
            studentRequest(get(summary)).andExpect(jsonPath("$.enrollmentStatus").value("COMPLETED"))
                    .andExpect(jsonPath("$.progressPercent").value(0.0));
        }
    }

    @Test
    void emptyPublishedCurriculumReturnsNoResumeTarget() throws Exception {
        first.setPublished(false);
        studentRequest(get(summary)).andExpect(jsonPath("$.totalLessons").value(0))
                .andExpect(jsonPath("$.progressPercent").value(0.0));
        studentRequest(get(summary + "/resume")).andExpect(jsonPath("$.reason").value("NO_PUBLISHED_LESSONS"))
                .andExpect(jsonPath("$.lesson").doesNotExist());
        studentRequest(get(summary + "/lessons")).andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void reportsRestrictStudentsAndApplyFiltersBeforePagination() throws Exception {
        User peer = account(STUDENT);
        User cancelled = account(STUDENT);
        var dropped = new Enrollment(cancelled, course);
        dropped.cancel();
        em.persist(dropped);
        em.persist(new Enrollment(peer, course));
        String instructor = token(account(INSTRUCTOR), INSTRUCTOR);
        String admin = token(account(ADMIN), ADMIN);
        String roster = summary + "/students";
        studentRequest(put(lessonPath + "/complete")).andExpect(status().isOk());
        send(token(peer, STUDENT), get(lessonPath)).andExpect(jsonPath("$.state").value("NOT_STARTED"));
        studentRequest(get(roster)).andExpect(status().isForbidden());
        send(instructor, get(roster)).andExpect(status().isNotFound());
        send(teacherToken, get(roster).param("sortBy", "progressPercent")
                .param("sortDirection", "desc").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].student.id").value(student.getId()))
                .andExpect(jsonPath("$.content[0].student.email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].progress.progressPercent").value(100.0));
        send(admin, get(roster).param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.content[0].student.id").value(peer.getId()));
        send(admin, get(ADMIN_LIST).param("courseId", course.getId().toString())
                .param("studentId", peer.getId().toString()).param("instructorId", owner.getId().toString())
                .param("enrollmentStatus", "ACTIVE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].progress.completedLessons").value(0));
        send(admin, get(ADMIN_LIST).param("courseId", course.getId().toString()).param("page", "99"))
                .andExpect(jsonPath("$.content").isEmpty()).andExpect(jsonPath("$.totalElements").value(2));
        studentRequest(get(MY)).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].student").doesNotHaveJsonPath());
    }

    @Test
    void databaseRolesAndEnrollmentOverrideClaimsAndOwnership() throws Exception {
        em.persist(new UserRole(owner, roles.findByName(STUDENT).orElseThrow()));
        send(token(student, ADMIN), get(ADMIN_LIST)).andExpect(status().isForbidden());
        send(teacherToken, get(summary + "/students")).andExpect(status().isOk());
        send(teacherToken, get(lessonPath)).andExpect(status().isNotFound());
        send(teacherToken, post(lessonPath + "/access")).andExpect(status().isNotFound());
        var studentRole = roles.findByName(STUDENT).orElseThrow();
        em.persist(new UserRole(em.find(User.class, student.getId()), roles.findByName(INSTRUCTOR).orElseThrow()));
        em.flush();
        jdbc.update("delete from user_roles where user_id=? and role_id=?", student.getId(), studentRole.getId());
        studentRequest(get(MY)).andExpect(status().isForbidden());
    }

    @Test
    void malformedRequestsLeaveProgressUntouched() throws Exception {
        studentRequest(post(lessonPath + "/access").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        studentRequest(put(lessonPath + "/complete").param("studentId", owner.getId().toString()))
                .andExpect(status().isBadRequest());
        studentRequest(get(MY).param("page", "2147483647").param("size", "2"))
                .andExpect(status().isBadRequest());
        studentRequest(get(MY).param("enrollmentStatus", "CANCELLED")).andExpect(status().isBadRequest());
        studentRequest(get(summary + "/lessons").param("state", "COMPLETED", "COMPLETED"))
                .andExpect(status().isBadRequest());
        assertEquals(0, progressCount());
    }

    @Test
    void rollbackRemovesFirstVisit() throws Exception {
        TestTransaction.flagForRollback();
        studentRequest(post(lessonPath + "/access")).andExpect(status().isOk());
        assertEquals(1, progressCount());
        TestTransaction.end();
        assertEquals(0, progressCount());
    }

    @ParameterizedTest
    @ValueSource(strings = {"first", "complete", "reverse", "cancel", "archive", "unpublish"})
    void competingWritesPreserveConsistentState(String scenario) throws Exception {
        lesson(2, true);
        if (scenario.equals("reverse")) {
            var existing = new LessonProgress(student, first);
            existing.markCompleted();
            em.persist(existing);
        }
        // Commit only this isolated fixture so both HTTP transactions can see it.
        TestTransaction.flagForCommit();
        TestTransaction.end();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var gate = new CyclicBarrier(2);
            var left = pool.submit(() -> compete(gate, studentToken, scenario.equals("first")
                    ? post(lessonPath + "/access") : put(lessonPath + "/complete")));
            var right = pool.submit(() -> switch (scenario) {
                case "first" -> compete(gate, studentToken, post(lessonPath + "/access"));
                case "complete" -> compete(gate, studentToken, put(lessonPath + "/complete"));
                case "reverse" -> compete(gate, studentToken, put(lessonPath + "/incomplete"));
                case "cancel" -> compete(gate, studentToken, post(enrollmentPath() + "/cancel"));
                case "archive" -> compete(gate, teacherToken, post(path + "/archive"));
                case "unpublish" -> compete(gate, teacherToken, post(curriculumPath() + "/unpublish"));
                default -> throw new IllegalArgumentException(scenario);
            });
            int code = left.get(30, TimeUnit.SECONDS);
            assertEquals(200, right.get(30, TimeUnit.SECONDS));
            switch (scenario) {
                case "cancel" -> {
                    assertTrue(code == 200 || code == 404, "Progress response " + code);
                    assertEquals("CANCELLED", jdbc.queryForObject("select status from enrollments where id=?",
                            String.class, enrollment.getId()));
                }
                case "archive" -> {
                    assertTrue(code == 200 || code == 409, "Progress response " + code);
                    assertEquals("ARCHIVED", jdbc.queryForObject("select status from courses where id=?",
                            String.class, course.getId()));
                }
                case "unpublish" -> {
                    assertTrue(code == 200 || code == 404, "Progress response " + code);
                    assertEquals(false, jdbc.queryForObject("select is_published from lessons where id=?",
                            Boolean.class, first.getId()));
                }
                default -> assertEquals(200, code);
            }
            assertEquals(code == 200 ? 1 : 0, progressCount());
            if (code == 200) {
                var row = jdbc.queryForMap("""
                        select is_completed, completed_at from lesson_progress
                        where student_id=? and lesson_id=?
                        """, student.getId(), first.getId());
                assertEquals(row.get("completed_at") != null, row.get("is_completed"));
                if (!scenario.equals("reverse")) {
                    assertEquals(!scenario.equals("first"), row.get("is_completed"));
                }
            }
        } finally {
            new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                Long id = course.getId();
                jdbc.update("delete from lesson_progress where course_id=? and student_id=?", id, student.getId());
                jdbc.update("delete from enrollments where id=?", enrollment.getId());
                jdbc.update("delete from lessons where module_id=?", module.getId());
                jdbc.update("delete from modules where id=?", module.getId());
                jdbc.update("delete from courses where id=? and instructor_id=?", id, owner.getId());
                jdbc.update("delete from user_roles where user_id in (?,?)", owner.getId(), student.getId());
                jdbc.update("delete from users where id in (?,?)", owner.getId(), student.getId());
            });
        }
    }

    private int compete(CyclicBarrier gate, String bearer, MockHttpServletRequestBuilder request) throws Exception {
        gate.await(10, TimeUnit.SECONDS);
        return mvc.perform(request.header("Authorization", bearer)).andReturn().getResponse().getStatus();
    }
}
