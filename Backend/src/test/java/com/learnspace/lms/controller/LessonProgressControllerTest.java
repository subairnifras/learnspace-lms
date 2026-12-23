package com.learnspace.lms.controller;

import com.learnspace.lms.config.MethodSecurityConfig;
import com.learnspace.lms.config.SecurityConfig;
import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.progress.*;
import com.learnspace.lms.exception.ProgressResourceNotFoundException;
import com.learnspace.lms.exception.ReadOnlyProgressException;
import com.learnspace.lms.exception.GlobalExceptionHandler;
import com.learnspace.lms.security.*;
import com.learnspace.lms.service.LessonProgressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(LessonProgressControllerTest.WebConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = "learnspace.security.cors.allowed-origins=http://localhost:5173")
class LessonProgressControllerTest {

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfig.class, MethodSecurityConfig.class, CurrentUserJwtAuthenticationConverter.class,
            JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, GlobalExceptionHandler.class,
            LessonProgressController.class})
    static class WebConfig {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean JwtDecoder decoder() { return mock(JwtDecoder.class); }
        @Bean CustomUserDetailsService accounts() { return mock(CustomUserDetailsService.class); }
        @Bean LessonProgressService lessonProgressService() { return mock(LessonProgressService.class); }
    }

    private static final String ROOT = "/api/v1";
    private static final String LESSON = ROOT + "/lessons/30/progress";
    private static final String COURSE = ROOT + "/courses/10/progress";
    private static final String MY = ROOT + "/progress/my";
    private static final String ADMIN = ROOT + "/admin/progress";
    @Autowired WebApplicationContext context;
    private LessonProgressService service;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        service = AopTestUtils.getUltimateTargetObject(context.getBean(LessonProgressService.class));
        reset(service);
    }

    @ParameterizedTest
    @CsvSource({
            "POST,/lessons/30/progress/access,STUDENT,INSTRUCTOR,state,IN_PROGRESS",
            "PUT,/lessons/30/progress/complete,STUDENT,ADMIN,state,COMPLETED",
            "PUT,/lessons/30/progress/incomplete,STUDENT,INSTRUCTOR,state,IN_PROGRESS",
            "GET,/lessons/30/progress,STUDENT,ADMIN,state,NOT_STARTED",
            "GET,/courses/10/progress,STUDENT,INSTRUCTOR,courseCode,SE",
            "GET,/courses/10/progress/lessons,STUDENT,ADMIN,content,[]",
            "GET,/courses/10/progress/resume,STUDENT,INSTRUCTOR,reason,NEXT_NOT_STARTED",
            "GET,/progress/my,STUDENT,ADMIN,content,[]",
            "GET,/courses/10/progress/students,INSTRUCTOR,STUDENT,content,[]",
            "GET,/courses/10/progress/students,ADMIN,STUDENT,content,[]",
            "GET,/admin/progress,ADMIN,INSTRUCTOR,content,[]"
    })
    void routeSecurityValidationAndResponse(String verb, String path, String role, String forbidden,
                                            String field, String value) throws Exception {
        var method = HttpMethod.valueOf(verb);
        var url = ROOT + path;
        mvc.perform(request(method, url)).andExpect(status().isUnauthorized());
        mvc.perform(request(method, url).with(user("other").roles(forbidden)))
                .andExpect(status().isForbidden());
        for (String body : List.of(" ", "{}")) {
            mvc.perform(request(method, url).with(user("caller").roles(role))
                            .contentType("application/json").content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                    .andExpect(header().string("Cache-Control", "no-store"));
        }
        mvc.perform(request(method, url).with(user("caller").roles(role)).param("override", "true"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(service);

        var unseen = new LessonProgressResponse(10, 20, 30, "Intro",
                LessonProgressResponse.State.NOT_STARTED, null, null);
        var started = new LessonProgressResponse(10, 20, 30, "Intro",
                LessonProgressResponse.State.IN_PROGRESS, null, Instant.EPOCH);
        var done = new LessonProgressResponse(10, 20, 30, "Intro",
                LessonProgressResponse.State.COMPLETED, Instant.EPOCH, Instant.EPOCH);
        when(service.recordAccess(30)).thenReturn(started);
        when(service.markCompleted(30)).thenReturn(done);
        when(service.markIncomplete(30)).thenReturn(started);
        when(service.getLessonProgress(30)).thenReturn(unseen);
        when(service.getCourseProgress(10)).thenReturn(new CourseProgressResponse(
                10, "SE", "Engineering", ACTIVE, 1, 0, BigDecimal.ZERO, null));
        when(service.resumeLearning(10)).thenReturn(new ResumeResponse(ResumeResponse.Reason.NEXT_NOT_STARTED, unseen));
        when(service.getLessonBreakdown(10, null, null, null)).thenReturn(empty());
        when(service.getMyProgress(null, null, null, null, null)).thenReturn(empty());
        when(service.getCourseStudents(10, null, null, null, null, null)).thenReturn(empty());
        when(service.getAdminProgress(null, null, null, null, null, null, null, null)).thenReturn(empty());
        var result = mvc.perform(request(method, url).with(user("caller").roles(role)))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
        if (field.equals("content")) {
            result.andExpect(jsonPath("$.content").isArray()).andExpect(jsonPath("$.totalElements").value(0));
        } else {
            result.andExpect(jsonPath("$." + field).value(value));
        }
        if (verb.equals("POST")) {
            verify(service).recordAccess(30);
        } else if (path.endsWith("/incomplete")) {
            verify(service).markIncomplete(30);
        }
    }

    private static <T> PageResponse<T> empty() {
        return new PageResponse<>(List.of(), 0, 20, 0, 0, true, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "+1", " 1", "1.5", "9223372036854775808", "abc", "１２"})
    void rejectsMalformedIds(String input) throws Exception {
        mvc.perform(get(ROOT + "/lessons/{id}/progress", input).with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ROOT + "/courses/{id}/progress", input).with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        for (String param : List.of("studentId", "courseId", "instructorId")) {
            mvc.perform(get(ADMIN).param(param, input).with(user("a").roles("ADMIN")))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors[0].field").value(param));
        }
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "page=1&page=1", "size=0", "size=101", "page=2147483648",
            "page=2147483647&size=2", "size=1.5", "page=", "sortBy=studentId", "sortBy=student.email",
            "sortDirection=ASC", "enrollmentStatus=CANCELLED", "enrollmentStatus=active", "state=COMPLETED",
            "studentId=1", "sortBy=courseCode&sortBy=courseTitle"})
    void rejectsInvalidOverviewOptions(String query) throws Exception {
        mvc.perform(get(java.net.URI.create(MY + "?" + query)).with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sortBy=courseCode", "sortDirection=desc", "state=completed",
            "state=ACTIVE", "state=IN_PROGRESS&state=IN_PROGRESS", "enrollmentStatus=ACTIVE"})
    void breakdownHasFixedOrderAndStrictStates(String query) throws Exception {
        mvc.perform(get(java.net.URI.create(COURSE + "/lessons?" + query)).with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsIdentityAndScopeOverrides() throws Exception {
        mvc.perform(put(LESSON + "/complete").param("studentId", "9").with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(COURSE + "/students").param("courseId", "99").with(user("i").roles("INSTRUCTOR")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ADMIN).param("studentId", "1", "1").with(user("a").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void forwardsOnlyRouteSpecificFilters() throws Exception {
        mvc.perform(get(COURSE + "/lessons").param("state", "NOT_STARTED").param("size", "10")
                .with(user("s").roles("STUDENT"))).andExpect(status().isOk());
        verify(service).getLessonBreakdown(10, "NOT_STARTED", null, 10);
        mvc.perform(get(MY).param("sortBy", "courseTitle").param("page", "2")
                .with(user("s").roles("STUDENT"))).andExpect(status().isOk());
        verify(service).getMyProgress(null, 2, null, "courseTitle", null);
        mvc.perform(get(COURSE + "/students").param("sortBy", "studentId").param("sortDirection", "asc")
                .with(user("i").roles("INSTRUCTOR"))).andExpect(status().isOk());
        verify(service).getCourseStudents(10, null, null, null, "studentId", "asc");
        mvc.perform(get(ADMIN).param("studentId", "2").param("courseId", "10").param("instructorId", "1")
                .param("enrollmentStatus", "ACTIVE").param("page", "0").param("size", "100")
                .param("sortBy", "progressPercent").param("sortDirection", "desc")
                .with(user("a").roles("ADMIN"))).andExpect(status().isOk());
        verify(service).getAdminProgress(2L, 10L, 1L, "ACTIVE", 0, 100, "progressPercent", "desc");
    }

    @Test
    void distinguishesConcealmentFromReadOnlyConflict() throws Exception {
        when(service.getLessonProgress(30)).thenThrow(new ProgressResourceNotFoundException());
        when(service.markCompleted(30)).thenThrow(new ReadOnlyProgressException());
        mvc.perform(get(LESSON).with(user("s").roles("STUDENT")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        mvc.perform(put(LESSON + "/complete").with(user("s").roles("STUDENT")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_RESOURCE_STATE"));
    }
}
