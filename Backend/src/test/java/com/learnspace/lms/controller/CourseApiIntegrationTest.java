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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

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
        "spring.sql.init.mode=never"
})
@ActiveProfiles("test")
@Transactional
class CourseApiIntegrationTest {

    private static final String ROOT = "/api/v1/courses";
    private static final String CHILD = "{\"title\":\"Intro\",\"sortOrder\":1}";
    private final String key = "T" + UUID.randomUUID();
    @Autowired WebApplicationContext context;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired RoleRepository roles;
    @Autowired JwtService jwt;
    private MockMvc mvc;
    private User owner;
    private User student;
    private String teacherToken;
    private String studentToken;

    @BeforeEach
    void setUp() {
        assertEquals("learnspace_lms_test", jdbc.queryForObject("select current_database()", String.class));
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = account(INSTRUCTOR);
        student = account(STUDENT);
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
        return mvc.perform(request.header("Authorization", bearer));
    }

    private long create(String path, String body) throws Exception {
        String json = send(teacherToken, post(path).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(json, "$.id").longValue();
    }

    private void update(String path) throws Exception {
        send(teacherToken, patch(path).contentType(APPLICATION_JSON).content("{\"title\":\"Updated\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated"));
    }

    @Test
    void instructorCreatesUpdatesAndDeletesInDependencyOrder() throws Exception {
        String c = ROOT + "/" + create(ROOT, """
                {"courseCode":"%s","title":"Course"}
                """.formatted(key));
        String m = c + "/modules/" + create(c + "/modules", CHILD);
        String l = m + "/lessons/" + create(m + "/lessons", CHILD);
        update(c);
        update(m);
        update(l);
        send(teacherToken, get(l)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated")).andExpect(jsonPath("$.published").value(false));
        send(teacherToken, delete(c)).andExpect(status().isConflict());
        send(teacherToken, delete(m)).andExpect(status().isConflict());
        for (String path : new String[]{l, m, c}) {
            send(teacherToken, delete(path)).andExpect(status().isNoContent());
            send(teacherToken, get(path)).andExpect(status().isNotFound());
        }
    }

    @Test
    void publicationAndArchivePreserveEligibleLearningAccess() throws Exception {
        Course course = new Course(owner, key, key);
        em.persist(course);
        Module visible = new Module(course, "Visible", 1);
        Module hidden = new Module(course, "Hidden", 2);
        em.persist(visible);
        em.persist(hidden);
        Lesson lesson = new Lesson(visible, "Lesson", 1);
        lesson.setContent("Protected");
        em.persist(lesson);
        Lesson draft = new Lesson(visible, "Draft", 2);
        em.persist(draft);
        String c = ROOT + "/" + course.getId();
        String m = c + "/modules/" + visible.getId();
        String l = m + "/lessons/" + lesson.getId();
        send(teacherToken, post(c + "/publish")).andExpect(status().isConflict());
        send(teacherToken, post(l + "/publish")).andExpect(status().isOk());
        send(teacherToken, post(l + "/unpublish")).andExpect(status().isOk());
        send(teacherToken, post(l + "/publish")).andExpect(status().isOk());
        send(teacherToken, post(c + "/publish")).andExpect(status().isOk());
        send(teacherToken, post(l + "/unpublish")).andExpect(status().isConflict());
        send(teacherToken, delete(l)).andExpect(status().isConflict());
        send(studentToken, get(ROOT).param("search", key)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        send(studentToken, get(l)).andExpect(status().isNotFound());
        Enrollment enrollment = new Enrollment(student, course);
        em.persist(enrollment);
        send(studentToken, get(c + "/modules")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("Visible"));
        send(studentToken, get(c + "/modules/" + hidden.getId())).andExpect(status().isNotFound());
        send(studentToken, get(m)).andExpect(status().isOk());
        send(studentToken, get(m + "/lessons")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].content").doesNotExist());
        send(studentToken, get(m + "/lessons/" + draft.getId())).andExpect(status().isNotFound());
        send(teacherToken, post(c + "/archive")).andExpect(status().isOk());
        em.find(Enrollment.class, enrollment.getId()).complete();
        send(studentToken, get(l)).andExpect(status().isOk()).andExpect(jsonPath("$.content").value("Protected"));
        send(studentToken, get(ROOT + "/enrolled").param("enrollmentStatus", "COMPLETED")
                .param("sortBy", "title").param("search", key)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("ARCHIVED"));
        send(studentToken, get(ROOT).param("search", key)).andExpect(jsonPath("$.totalElements").value(0));
        send(teacherToken, patch(l).contentType(APPLICATION_JSON).content("{\"title\":\"No\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void signedTokensCannotOverrideDatabaseRolesOrOwnership() throws Exception {
        Course course = new Course(owner, key, key);
        em.persist(course);
        String c = ROOT + "/" + course.getId();
        String admin = token(account(ADMIN), ADMIN);
        String other = token(account(INSTRUCTOR), INSTRUCTOR);
        String stale = token(student, ADMIN);
        send(stale, get("/api/v1/admin/courses")).andExpect(status().isForbidden());
        send(admin, get("/api/v1/admin/courses").param("status", "DRAFT")
                .param("instructorId", owner.getId().toString()).param("search", key))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        send(teacherToken, get(ROOT + "/my").param("status", "DRAFT"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        send(other, get(c)).andExpect(status().isNotFound());
        send(other, delete(c)).andExpect(status().isNotFound());
        send(admin, delete(c)).andExpect(status().isForbidden());
        send(teacherToken, get(c)).andExpect(status().isOk());
        mvc.perform(get(c).header("Authorization", teacherToken + "invalid")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"studyPlan", "assignment", "enrollment"})
    void protectsDraftDependencies(String dependency) throws Exception {
        Course course = new Course(owner, key, key);
        em.persist(course);
        switch (dependency) {
            case "studyPlan" -> em.persist(new StudyPlan(student, course, "Plan", LocalDate.now()));
            case "assignment" -> em.persist(new Assignment(course, "Test", Instant.now().plusSeconds(86400),
                    BigDecimal.TEN));
            case "enrollment" -> em.persist(new Enrollment(student, course));
        }
        send(teacherToken, delete(ROOT + "/" + course.getId())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_CONFLICT"));
        assertNotNull(em.find(Course.class, course.getId()));
        if (dependency.equals("studyPlan")) {
            assertEquals(1L, jdbc.queryForObject("select count(*) from study_plans where course_id = ?",
                    Long.class, course.getId()));
        }
    }

    @Test
    void incompleteProgressSurvivesUnpublicationAndBlocksDeletion() throws Exception {
        Course course = new Course(owner, key, key);
        course.setStatus(PUBLISHED);
        em.persist(course);
        Module module = new Module(course, "Module", 1);
        em.persist(module);
        Lesson first = new Lesson(module, "First", 1);
        Lesson second = new Lesson(module, "Second", 2);
        first.setPublished(true);
        second.setPublished(true);
        em.persist(first);
        em.persist(second);
        em.persist(new Enrollment(student, course));
        em.flush();
        LessonProgress progress = new LessonProgress(student, first);
        em.persist(progress);
        String path = ROOT + "/" + course.getId() + "/modules/" + module.getId() + "/lessons/" + first.getId();
        send(teacherToken, post(path + "/unpublish")).andExpect(status().isOk());
        send(teacherToken, delete(path)).andExpect(status().isConflict());
        assertNotNull(em.find(LessonProgress.class, progress.getId()));
    }
}
