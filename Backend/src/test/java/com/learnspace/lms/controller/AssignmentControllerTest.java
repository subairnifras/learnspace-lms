package com.learnspace.lms.controller;

import com.learnspace.lms.config.MethodSecurityConfig;
import com.learnspace.lms.config.SecurityConfig;
import com.learnspace.lms.entity.Assignment;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.mapper.AssignmentMapper;
import com.learnspace.lms.repository.AssignmentRepository;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.SubmissionRepository;
import com.learnspace.lms.exception.GlobalExceptionHandler;
import com.learnspace.lms.security.*;
import com.learnspace.lms.service.AssignmentAccessService;
import com.learnspace.lms.service.AssignmentLifecyclePolicy;
import com.learnspace.lms.service.AssignmentService;
import com.learnspace.lms.validation.RequestDtoValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(AssignmentControllerTest.WebConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = "learnspace.security.cors.allowed-origins=http://localhost:5173")
class AssignmentControllerTest {

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfig.class, MethodSecurityConfig.class, CurrentUserJwtAuthenticationConverter.class,
            JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, GlobalExceptionHandler.class,
            AssignmentController.class, AssignmentService.class, AssignmentMapper.class,
            AssignmentLifecyclePolicy.class, RequestDtoValidator.class})
    static class WebConfig {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean JwtDecoder decoder() { return mock(JwtDecoder.class); }
        @Bean CustomUserDetailsService accounts() { return mock(CustomUserDetailsService.class); }
        @Bean LocalValidatorFactoryBean validator() { return new LocalValidatorFactoryBean(); }
        @Bean Clock clock() { return Clock.fixed(NOW, ZoneOffset.UTC); }
        @Bean AssignmentAccessService access() { return mock(AssignmentAccessService.class); }
        @Bean CourseRepository courses() { return mock(CourseRepository.class); }
        @Bean AssignmentRepository assignments() { return mock(AssignmentRepository.class); }
        @Bean SubmissionRepository submissions() { return mock(SubmissionRepository.class); }
    }

    private static final Instant NOW = Instant.parse("2030-01-01T00:00:00Z");
    private static final String COURSE = "/api/v1/courses/10/assignments";
    private static final String DETAIL = COURSE + "/50";
    private static final String MY = "/api/v1/assignments/my";
    private static final String UPCOMING = "/api/v1/assignments/upcoming";
    private static final String ADMIN = "/api/v1/admin/assignments";
    private static final String CREATE = """
            {"title":" Brief ","instructions":"Line 1\\nLine 2","maxMarks":25.00,"dueAt":"2030-02-01T00:00:00.123456Z"}
            """;

    @Autowired WebApplicationContext context;
    @Autowired AssignmentAccessService access;
    @Autowired CourseRepository courses;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;
    private MockMvc mvc;
    private Assignment row;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        reset(access, courses, assignments, submissions);
        var course = new Course(new User("Test", "Owner", "test@example.org", "unused"), "SE", "Intro");
        ReflectionTestUtils.setField(course, "id", 10L);
        course.setStatus(CourseStatus.PUBLISHED);
        row = persisted(new Assignment(course, "Brief", NOW.plusSeconds(60), BigDecimal.TEN));
        row.setDescription("Original");
        row.setInstructions("Keep");
        when(access.requireInstructorId()).thenReturn(1L);
        when(access.requireStudentId()).thenReturn(2L);
        when(access.requireCourseRead(course)).thenReturn(AssignmentAccessService.Scope.STUDENT);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(courses.lockOwnedCourse(10L, 1L)).thenReturn(Optional.of(course));
        when(assignments.lockAssignment(10, 50)).thenReturn(Optional.of(row));
        when(assignments.findStudentAssignment(2, 10, 50)).thenReturn(Optional.of(row));
        when(assignments.saveAndFlush(any(Assignment.class))).thenAnswer(i -> persisted(i.getArgument(0)));
        when(assignments.findStudentAssignments(eq(2L), any(), any(), eq(NOW), any(), any(), any(), any()))
                .thenReturn(Page.empty());
        when(assignments.findAdminAssignments(any(), any(), any(), eq(NOW), any(), any(), any(), any()))
                .thenReturn(Page.empty());
        when(assignments.findUpcomingAssignments(eq(2L), any(), eq(NOW), any(), any(), any(), any()))
                .thenReturn(Page.empty());
    }

    private Assignment persisted(Assignment assignment) {
        ReflectionTestUtils.setField(assignment, "id", 50L);
        ReflectionTestUtils.setField(assignment, "createdAt", NOW);
        ReflectionTestUtils.setField(assignment, "updatedAt", NOW);
        return assignment;
    }

    @ParameterizedTest
    @CsvSource({
            "POST," + COURSE + ",INSTRUCTOR,ADMIN,201",
            "GET," + COURSE + ",STUDENT,OTHER,200",
            "GET," + DETAIL + ",STUDENT,OTHER,200",
            "PATCH," + DETAIL + ",INSTRUCTOR,STUDENT,200",
            "DELETE," + DETAIL + ",INSTRUCTOR,ADMIN,204",
            "POST," + DETAIL + "/publish,INSTRUCTOR,ADMIN,200",
            "POST," + DETAIL + "/unpublish,INSTRUCTOR,STUDENT,200",
            "GET," + MY + ",STUDENT,ADMIN,200",
            "GET," + UPCOMING + ",STUDENT,INSTRUCTOR,200",
            "GET," + ADMIN + ",ADMIN,INSTRUCTOR,200"
    })
    void routeMatrix(String verb, String url, String allowed, String denied, int expected) throws Exception {
        var method = HttpMethod.valueOf(verb);
        mvc.perform(request(method, url)).andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(request(method, url).with(user("other").roles(denied))).andExpect(status().isForbidden())
                .andExpect(header().string("Cache-Control", "no-store"));
        verifyNoInteractions(access, courses, assignments);
        var call = request(method, url).with(user("actor").roles(allowed));
        if (expected == 201 || method == HttpMethod.PATCH) {
            call.contentType("application/json").content(CREATE);
        } else {
            for (String body : List.of(" ", "{}")) {
                mvc.perform(request(method, url).with(user("actor").roles(allowed)).content(body))
                        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
            }
        }
        row.setPublished(url.endsWith("/unpublish") || method == HttpMethod.GET);
        var response = mvc.perform(call).andExpect(status().is(expected))
                .andExpect(header().string("Cache-Control", "no-store"));
        if (expected == 204) {
            response.andExpect(content().string(""));
            verify(assignments).delete(row);
        } else if (method == HttpMethod.GET && !url.equals(DETAIL)) {
            response.andExpect(jsonPath("$.content").isArray()).andExpect(jsonPath("$.totalElements").value(0));
            switch (url) {
                case COURSE -> verify(assignments).findStudentAssignments(eq(2L), eq(10L), isNull(),
                        eq(NOW), isNull(), isNull(), isNull(), any());
                case MY -> verify(assignments).findStudentAssignments(eq(2L), isNull(), isNull(),
                        eq(NOW), isNull(), isNull(), isNull(), any());
                case UPCOMING -> verify(assignments).findUpcomingAssignments(eq(2L), isNull(),
                        eq(NOW), isNull(), isNull(), isNull(), any());
                case ADMIN -> verify(assignments).findAdminAssignments(isNull(), isNull(), isNull(),
                        eq(NOW), isNull(), isNull(), isNull(), any());
                default -> throw new AssertionError(url);
            }
        } else {
            response.andExpect(jsonPath("$.id").value(50)).andExpect(jsonPath("$.courseId").value(10))
                    .andExpect(jsonPath("$.published").value(url.endsWith("/publish") || method == HttpMethod.GET));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "INSTRUCTOR"})
    void staffCanReadCourseListAndDetail(String role) throws Exception {
        when(access.requireCourseRead(any())).thenReturn(role.equals("ADMIN")
                ? AssignmentAccessService.Scope.ADMIN : AssignmentAccessService.Scope.OWNER);
        when(assignments.findByIdAndCourse_Id(50L, 10L)).thenReturn(Optional.of(row));
        when(assignments.findInstructorAssignment(1, 10, 50)).thenReturn(Optional.of(row));
        when(assignments.findInstructorAssignments(eq(1L), eq(10L), any(), eq(NOW), any(), any(), any(), any()))
                .thenReturn(Page.empty());
        mvc.perform(get(COURSE).with(user("staff").roles(role))).andExpect(status().isOk());
        mvc.perform(get(DETAIL).with(user("staff").roles(role))).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void creationReturnsCanonicalLocationAndExposesHeaderToFrontend() throws Exception {
        mvc.perform(post(COURSE).with(user("owner").roles("INSTRUCTOR"))
                        .header("Origin", "http://localhost:5173").contentType("application/json;charset=UTF-8")
                        .content(CREATE))
                .andExpect(status().isCreated()).andExpect(header().string("Location", DETAIL))
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Location")))
                .andExpect(jsonPath("$.title").value("Brief"))
                .andExpect(jsonPath("$.instructions").value("Line 1\nLine 2"))
                .andExpect(jsonPath("$.dueAt").value("2030-02-01T00:00:00.123456Z"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void patchPreservesOmissionsAndClearsExplicitNull() throws Exception {
        mvc.perform(patch(DETAIL).with(user("owner").roles("INSTRUCTOR")).contentType("application/json")
                        .content("{\"description\":null,\"maxMarks\":99999.99}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").hasJsonPath())
                .andExpect(jsonPath("$.description").isEmpty()).andExpect(jsonPath("$.instructions").value("Keep"))
                .andExpect(jsonPath("$.maxMarks").value(99999.99));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "null", "[]", "{", "{} {}", "{\"title\":\"a\",\"title\":\"b\"}",
            "{\"id\":1}", "{\"published\":true}", "{\"courseId\":1}", "{\"status\":\"DRAFT\"}",
            "{\"title\":1}", "{\"description\":false}", "{\"instructions\":[]}", "{\"dueAt\":123}",
            "{\"maxMarks\":\"25\"}", "{\"maxMarks\":NaN}", "{\"title\":\"a\\u0000b\"}"})
    void rejectsInvalidJsonAndCoercion(String body) throws Exception {
        mvc.perform(patch(DETAIL).with(user("owner").roles("INSTRUCTOR")).contentType("application/json")
                        .content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(header().string("Cache-Control", "no-store"));
        verifyNoInteractions(courses, assignments);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"title\":null}", "{\"title\":\"  \"}", "{\"maxMarks\":null}",
            "{\"maxMarks\":1.000}", "{\"maxMarks\":1e0}", "{\"maxMarks\":25.0E1}",
            "{\"maxMarks\":100000}", "{\"maxMarks\":0}", "{\"dueAt\":null}",
            "{\"dueAt\":\"2031-01-01T00:00:00+00:00\"}", "{\"dueAt\":\"2031-01-01T00:00:00.0000000Z\"}"})
    void rejectsInvalidPatchValues(String body) throws Exception {
        mvc.perform(patch(DETAIL).with(user("owner").roles("INSTRUCTOR")).contentType("application/json")
                        .content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(courses, assignments);
    }

    @Test
    void missingFieldsBadEncodingAndUnsupportedMedia() throws Exception {
        var owner = user("owner").roles("INSTRUCTOR");
        mvc.perform(post(COURSE).with(owner).contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.length()").value(3));
        mvc.perform(post(COURSE).with(owner).contentType("application/json").content(new byte[]{(byte) 0xff}))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(post(COURSE).with(owner).content(CREATE)).andExpect(status().isUnsupportedMediaType());
        for (String type : List.of("text/plain", "application/json;charset=ISO-8859-1")) {
            mvc.perform(patch(DETAIL).with(owner).contentType(type).content("{}"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        }
        verifyNoInteractions(courses, assignments);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "+1", "1.0", "١", "9223372036854775808"})
    void strictPathIds(String id) throws Exception {
        mvc.perform(get(COURSE + "/{id}", id).with(user("reader").roles("ADMIN")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(courses, assignments);
    }

    @Test
    void rejectsQueryOverridesDuplicatesAndInvalidFilters() throws Exception {
        var actor = user("reader").roles("STUDENT", "ADMIN", "INSTRUCTOR");
        for (var call : List.of(get(DETAIL).param("page", "1"), delete(DETAIL).param("id", "51"),
                post(COURSE).contentType("application/json").content(CREATE).param("published", "true"),
                get(COURSE).param("courseId", "20"), get(MY).param("size", "5", "5"),
                get(UPCOMING).param("status", "OPEN"), get(ADMIN).param("sortBy", "course.id"))) {
            mvc.perform(call.with(actor)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
        verifyNoInteractions(assignments);
    }

    @Test
    void deniesUnmatchedRoutesAndTranslatesProtectedWork() throws Exception {
        var actor = user("owner").roles("INSTRUCTOR");
        mvc.perform(put(DETAIL).with(actor)).andExpect(status().isForbidden());
        mvc.perform(post(DETAIL + "/grade").with(actor)).andExpect(status().isForbidden());
        when(submissions.existsByAssignment_Id(50L)).thenReturn(true);
        mvc.perform(delete(DETAIL).with(actor)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_CONFLICT"))
                .andExpect(header().string("Cache-Control", "no-store"));
    }
}
