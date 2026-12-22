package com.learnspace.lms.controller;

import com.learnspace.lms.config.MethodSecurityConfig;
import com.learnspace.lms.config.SecurityConfig;
import com.learnspace.lms.dto.common.PageResponse;
import com.learnspace.lms.dto.enrollment.EnrollmentResponse;
import com.learnspace.lms.exception.DuplicateEnrollmentException;
import com.learnspace.lms.exception.GlobalExceptionHandler;
import com.learnspace.lms.security.*;
import com.learnspace.lms.service.EnrollmentService;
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

import java.time.Instant;
import java.util.List;

import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(EnrollmentControllerTest.WebConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = "learnspace.security.cors.allowed-origins=http://localhost:5173")
class EnrollmentControllerTest {

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfig.class, MethodSecurityConfig.class, CurrentUserJwtAuthenticationConverter.class,
            JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, GlobalExceptionHandler.class,
            EnrollmentController.class})
    static class WebConfig {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean JwtDecoder decoder() { return mock(JwtDecoder.class); }
        @Bean CustomUserDetailsService accounts() { return mock(CustomUserDetailsService.class); }
        @Bean EnrollmentService enrollmentService() { return mock(EnrollmentService.class); }
    }

    private static final String ROOT = "/api/v1";
    private static final String JOIN = ROOT + "/courses/10/enroll";
    private static final String MY = ROOT + "/enrollments/my";
    private static final String ADMIN = ROOT + "/admin/enrollments";
    @Autowired WebApplicationContext context;
    private EnrollmentService service;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        service = AopTestUtils.getUltimateTargetObject(context.getBean(EnrollmentService.class));
        reset(service);
    }

    @ParameterizedTest
    @CsvSource({
            "POST,/courses/10/enroll,STUDENT,ADMIN",
            "GET,/enrollments/my,STUDENT,INSTRUCTOR",
            "GET,/enrollments/3,STUDENT,OTHER",
            "GET,/enrollments/3,INSTRUCTOR,OTHER",
            "GET,/enrollments/3,ADMIN,OTHER",
            "POST,/enrollments/3/cancel,STUDENT,ADMIN",
            "POST,/enrollments/3/reactivate,STUDENT,INSTRUCTOR",
            "GET,/courses/10/enrollments,INSTRUCTOR,STUDENT",
            "GET,/courses/10/enrollments,ADMIN,STUDENT",
            "GET,/admin/enrollments,ADMIN,INSTRUCTOR",
            "GET,/courses/10/enrollment,STUDENT,ADMIN"
    })
    void routeSecurityAndBodies(String verb, String path, String role, String denied) throws Exception {
        var method = HttpMethod.valueOf(verb);
        String url = ROOT + path;
        mvc.perform(request(method, url)).andExpect(status().isUnauthorized());
        mvc.perform(request(method, url).with(user("other").roles(denied)))
                .andExpect(status().isForbidden());
        mvc.perform(request(method, url).with(user("viewer").roles(role)).contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(header().string("Cache-Control", "no-store"));
        verifyNoInteractions(service);

        var active = new EnrollmentResponse(3L, 10L, "SE101", "Intro", ACTIVE, Instant.EPOCH, null, null);
        var cancelled = new EnrollmentResponse(3L, 10L, "SE101", "Intro", CANCELLED, Instant.EPOCH, null, null);
        when(service.enroll(10)).thenReturn(active);
        when(service.getEnrollment(3)).thenReturn(active);
        when(service.getMyEnrollment(10)).thenReturn(active);
        when(service.cancel(3)).thenReturn(cancelled);
        when(service.reactivate(3)).thenReturn(active);
        when(service.getMyEnrollments(null, null, null, null, null, null))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));
        when(service.getCourseEnrollments(10, null, null, null, null, null))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));
        when(service.getAdminEnrollments(null, null, null, null, null, null, null, null, null))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));
        var result = mvc.perform(request(method, url).with(user("viewer").roles(role)))
                .andExpect(status().is(url.equals(JOIN) ? 201 : 200))
                .andExpect(header().string("Cache-Control", "no-store"));
        if (url.equals(JOIN)) {
            result.andExpect(header().string("Location", ROOT + "/enrollments/3"));
        }
        if (url.equals(MY) || url.endsWith("/enrollments")) {
            result.andExpect(jsonPath("$.content").isArray());
        } else {
            result.andExpect(jsonPath("$.id").value(3)).andExpect(jsonPath("$.student").doesNotExist())
                    .andExpect(jsonPath("$.status").value(path.endsWith("/cancel") ? "CANCELLED" : "ACTIVE"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=101", "page=2147483647&size=2", "page=2147483648",
            "page=1&page=1", "size=0", "sortBy=course.title", "sortDirection=ASC", "status=active",
            "status=ACTIVE,CANCELLED", "studentId=1", "unknown=x", "search=%00", "size=1.5"})
    void invalidHistory(String query) throws Exception {
        mvc.perform(get(java.net.URI.create(MY + "?" + query)).with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "+1", "1.5", " 1", "9223372036854775808", "abc"})
    void invalidIdentifiers(String value) throws Exception {
        mvc.perform(get(ROOT + "/enrollments/{id}", value).with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ADMIN).param("courseId", value).with(user("a").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsOverridesAndUnsupportedFilters() throws Exception {
        mvc.perform(post(JOIN).param("studentId", "9").with(user("s").roles("STUDENT")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ROOT + "/courses/10/enrollments").param("search", "x")
                .with(user("i").roles("INSTRUCTOR"))).andExpect(status().isBadRequest());
        mvc.perform(get(ROOT + "/enrollments/3").param("status", "ACTIVE")
                .with(user("s").roles("STUDENT"))).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void forwardsValidatedFilters() throws Exception {
        mvc.perform(get(ADMIN).with(user("a").roles("ADMIN")).param("courseId", "10")
                .param("studentId", "2").param("instructorId", "1").param("status", "CANCELLED")
                .param("search", " literal% ").param("page", "2").param("size", "5")
                .param("sortBy", "courseTitle").param("sortDirection", "asc")).andExpect(status().isOk());
        verify(service).getAdminEnrollments(2L, 10L, 1L, CANCELLED, "literal%", 2, 5, "courseTitle", "asc");
    }

    @Test
    void duplicateReturnsConflict() throws Exception {
        when(service.enroll(10)).thenThrow(new DuplicateEnrollmentException());
        mvc.perform(post(JOIN).with(user("s").roles("STUDENT")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_ENROLLMENT"));
    }
}
