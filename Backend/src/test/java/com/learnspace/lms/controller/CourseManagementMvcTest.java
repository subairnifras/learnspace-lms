package com.learnspace.lms.controller;

import com.learnspace.lms.config.MethodSecurityConfig;
import com.learnspace.lms.config.SecurityConfig;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Lesson;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.GlobalExceptionHandler;
import com.learnspace.lms.mapper.*;
import com.learnspace.lms.repository.*;
import com.learnspace.lms.security.*;
import com.learnspace.lms.service.*;
import com.learnspace.lms.validation.RequestDtoValidator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.*;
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

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(CourseManagementMvcTest.WebConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = "learnspace.security.cors.allowed-origins=http://localhost:5173")
class CourseManagementMvcTest {

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({SecurityConfig.class, MethodSecurityConfig.class, CurrentUserJwtAuthenticationConverter.class,
            JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class, GlobalExceptionHandler.class,
            CourseController.class, ModuleController.class, LessonController.class,
            CourseService.class, ModuleService.class, LessonService.class, CourseAccessService.class,
            CourseMapper.class, ModuleMapper.class, LessonMapper.class})
    static class WebConfig {
        @Bean JsonMapper jsonMapper() { return JsonMapper.builder().build(); }
        @Bean JwtDecoder decoder() { return mock(JwtDecoder.class); }
        @Bean CustomUserDetailsService accounts() { return mock(CustomUserDetailsService.class); }
        @Bean UserRepository users() { return mock(UserRepository.class); }
        @Bean CourseRepository courses() { return mock(CourseRepository.class); }
        @Bean ModuleRepository modules() { return mock(ModuleRepository.class); }
        @Bean LessonRepository lessons() { return mock(LessonRepository.class); }
        @Bean LessonProgressRepository progress() { return mock(LessonProgressRepository.class); }
        @Bean EnrollmentRepository enrollments() { return mock(EnrollmentRepository.class); }
        @Bean LocalValidatorFactoryBean beanValidator() { return new LocalValidatorFactoryBean(); }
        @Bean RequestDtoValidator validator(LocalValidatorFactoryBean beanValidator) {
            return new RequestDtoValidator(beanValidator);
        }
    }

    private static final String ROOT = "/api/v1/courses";
    private static final String ADMIN_LIST = "/api/v1/admin/courses";
    private static final String C = ROOT + "/10";
    private static final String MODULES = C + "/modules";
    private static final String M = MODULES + "/20";
    private static final String LESSONS = M + "/lessons";
    private static final String L = LESSONS + "/30";
    private static final String AUTH = "Authorization";
    private static final String TOKEN = "Bearer test";
    private static final String PATCH = "{\"title\":\"Updated\"}";
    private static final String CREATE = "{\"title\":\"Intro\",\"sortOrder\":1}";

    @Autowired WebApplicationContext context;
    @Autowired JwtDecoder decoder;
    @Autowired CustomUserDetailsService accounts;
    @Autowired UserRepository users;
    @Autowired CourseRepository courses;
    @Autowired ModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired LessonProgressRepository progress;
    @Autowired EnrollmentRepository enrollments;
    private MockMvc mvc;
    private final User user = new User("Test", "Teacher", "test@example.org", "hash");
    private final Course course = new Course(user, "SE101", "Intro");
    private final Module module = new Module(course, "Intro", 1);
    private final Lesson lesson = new Lesson(module, "Intro", 1);

    @BeforeEach
    void setUp() {
        reset(decoder, accounts, users, courses, modules, lessons, progress, enrollments);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        ReflectionTestUtils.setField(user, "id", 1L);
        persisted(course, 10L);
        persisted(module, 20L);
        persisted(lesson, 30L);
        when(decoder.decode("test")).thenReturn(Jwt.withTokenValue("test").header("alg", "HS256")
                .subject("1").claim("roles", List.of("ADMIN", "INSTRUCTOR")).build());
        login(INSTRUCTOR);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(courses.lockOwnedCourse(10L, 1L)).thenReturn(Optional.of(course));
        when(modules.findByIdAndCourse_Id(20L, 10L)).thenReturn(Optional.of(module));
        when(lessons.findByIdAndModule_IdAndCourse_Id(30L, 20L, 10L)).thenReturn(Optional.of(lesson));
        when(courses.saveAndFlush(any(Course.class))).thenAnswer(i -> persisted(i.getArgument(0), 10L));
        when(modules.saveAndFlush(any(Module.class))).thenAnswer(i -> persisted(i.getArgument(0), 20L));
        when(lessons.saveAndFlush(any(Lesson.class))).thenAnswer(i -> persisted(i.getArgument(0), 30L));
    }

    private void login(RoleName role) {
        when(accounts.loadUserById(1L)).thenAnswer(i -> new CustomUserDetails(user, Set.of(role)));
    }

    private static <T> T persisted(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        ReflectionTestUtils.setField(entity, "createdAt", Instant.EPOCH);
        ReflectionTestUtils.setField(entity, "updatedAt", Instant.EPOCH);
        return entity;
    }

    record Route(String method, String path, String body, int status) {
        @Override public String toString() { return method + " " + path; }
    }

    static Stream<Route> routes() {
        return Stream.of(
                new Route("POST", ROOT, "{\"courseCode\":\"se101\",\"title\":\"Intro\"}", 201),
                new Route("GET", ROOT + "/my", null, 200),
                new Route("GET", C, null, 200),
                new Route("PATCH", C, PATCH, 200),
                new Route("DELETE", C, null, 204),
                new Route("POST", C + "/publish", null, 200),
                new Route("POST", C + "/archive", null, 200),
                new Route("GET", ROOT, null, 200),
                new Route("GET", ADMIN_LIST, null, 200),
                new Route("GET", ROOT + "/enrolled", null, 200),
                new Route("POST", MODULES, CREATE, 201),
                new Route("GET", MODULES, null, 200),
                new Route("GET", M, null, 200),
                new Route("PATCH", M, PATCH, 200),
                new Route("DELETE", M, null, 204),
                new Route("POST", LESSONS, CREATE, 201),
                new Route("GET", LESSONS, null, 200),
                new Route("GET", L, null, 200),
                new Route("PATCH", L, PATCH, 200),
                new Route("DELETE", L, null, 204),
                new Route("POST", L + "/publish", null, 200),
                new Route("POST", L + "/unpublish", null, 200));
    }

    @ParameterizedTest
    @MethodSource("routes")
    void requiresAuthentication(Route route) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(route.method()), route.path()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @ParameterizedTest
    @MethodSource("routes")
    void authorizedEndpointReturnsContractResponse(Route route) throws Exception {
        String path = route.path();
        if (path.equals(ADMIN_LIST)) login(ADMIN);
        if (path.equals(ROOT + "/enrolled")) login(STUDENT);
        if (path.equals(C + "/archive") || path.equals(ROOT) && route.method().equals("GET")
                || path.equals(ROOT + "/enrolled")) course.setStatus(PUBLISHED);
        lesson.setPublished(path.endsWith("/unpublish"));
        when(lessons.countByCourse_IdAndPublishedTrue(10L)).thenReturn(1L);
        when(modules.findAllByCourse_IdOrderBySortOrderAsc(10L)).thenReturn(List.of(module));
        when(lessons.findAllByModule_IdOrderBySortOrderAsc(20L)).thenReturn(List.of(lesson));
        var page = PageRequest.of(0, 20, Sort.Direction.DESC, "createdAt", "id");
        var results = new PageImpl<>(List.of(course), page, 1);
        when(courses.findAll(page)).thenReturn(results);
        when(courses.findAllByStatus(PUBLISHED, page)).thenReturn(results);
        when(courses.findAllByInstructor_Id(1L, page)).thenReturn(results);
        var enrolled = PageRequest.of(0, 20, Sort.Direction.DESC, "course.createdAt", "course.id");
        when(enrollments.findAllByStudent_IdAndStatusInAndCourse_StatusIn(
                1L, Set.of(ACTIVE, COMPLETED), Set.of(PUBLISHED, ARCHIVED), enrolled))
                .thenReturn(new PageImpl<>(List.of(new Enrollment(user, course)), enrolled, 1));

        var req = request(HttpMethod.valueOf(route.method()), path).header(AUTH, TOKEN);
        if (route.body() != null) req.contentType(APPLICATION_JSON).content(route.body());
        var result = mvc.perform(req).andExpect(status().is(route.status()));
        if (route.status() == 204) {
            result.andExpect(content().string(""));
            return;
        }
        result.andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON));
        if (route.method().equals("GET") && (path.equals(MODULES) || path.equals(LESSONS))) {
            result.andExpect(jsonPath("$[0].title").value("Intro"))
                    .andExpect(jsonPath("$[0].content").doesNotExist());
        } else if (route.method().equals("GET") && !List.of(C, M, L).contains(path)) {
            result.andExpect(jsonPath("$.content[0].id").value(10)).andExpect(jsonPath("$.size").value(20));
        } else {
            result.andExpect(jsonPath("$.title").value(route.method().equals("PATCH") ? "Updated" : "Intro"))
                    .andExpect(jsonPath("$.instructor.passwordHash").doesNotExist());
        }
        if (path.equals(C + "/publish")) result.andExpect(jsonPath("$.status").value("PUBLISHED"));
        if (path.equals(C + "/archive")) result.andExpect(jsonPath("$.status").value("ARCHIVED"));
        if (path.equals(L + "/publish")) result.andExpect(jsonPath("$.published").value(true));
        if (path.equals(L + "/unpublish")) result.andExpect(jsonPath("$.published").value(false));
    }

    static Stream<Route> writes() {
        return routes().filter(r -> !r.method().equals("GET"));
    }

    @ParameterizedTest
    @MethodSource("writes")
    void writesRejectStudentsAndAdminOnlyAccountsBeforeParsing(Route route) throws Exception {
        for (RoleName role : List.of(STUDENT, ADMIN)) {
            login(role);
            mvc.perform(request(HttpMethod.valueOf(route.method()), route.path()).header(AUTH, TOKEN))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        }
        verifyNoInteractions(courses, modules, lessons);
    }

    @Test
    void reservedListingsAndDefaultDenyUseDatabaseRoles() throws Exception {
        login(STUDENT);
        mvc.perform(get(ROOT + "/my").header(AUTH, TOKEN)).andExpect(status().isForbidden());
        mvc.perform(get(ADMIN_LIST).header(AUTH, TOKEN)).andExpect(status().isForbidden());
        login(INSTRUCTOR);
        mvc.perform(get(ROOT + "/enrolled").header(AUTH, TOKEN)).andExpect(status().isForbidden());
        mvc.perform(get(C + "/unexpected").header(AUTH, TOKEN)).andExpect(status().isForbidden());
        verifyNoInteractions(courses);
    }

    @Test
    void rejectsInvalidBearerToken() throws Exception {
        when(decoder.decode("bad")).thenThrow(new BadJwtException("bad"));
        mvc.perform(get(C).header(AUTH, "Bearer bad")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"status\":\"PUBLISHED\"}", "{\"title\":1}",
            "{\"title\":\"A\",\"title\":\"B\"}", "{\"title\":\"A\"} {}", "{\"published\":true}",
            "{\"unknown\":null}", "{\"instructorId\":1}", "null", "[1]", "{"})
    void strictPatchRejectsMalformedAndProtectedFields(String body) throws Exception {
        for (String path : List.of(C, M, L)) {
            mvc.perform(patch(path).header(AUTH, TOKEN).contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
        verifyNoInteractions(courses, modules, lessons);
    }

    @ParameterizedTest
    @ValueSource(strings = {ROOT, MODULES, LESSONS})
    void createRequiresJsonAndRejectsDuplicateFields(String path) throws Exception {
        mvc.perform(post(path).header(AUTH, TOKEN).contentType("text/plain").content(CREATE))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post(path).header(AUTH, TOKEN).content(CREATE)).andExpect(status().isUnsupportedMediaType());
        mvc.perform(post(path).header(AUTH, TOKEN).contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        String extra = path.equals(ROOT) ? "\"courseCode\":\"ABC\"" : "\"sortOrder\":1";
        mvc.perform(post(path).header(AUTH, TOKEN).contentType(APPLICATION_JSON)
                .content("{\"title\":\"a\",\"title\":\"b\"," + extra + "}"))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {C, M, L})
    void explicitNullMandatoryFieldReturnsValidationError(String path) throws Exception {
        mvc.perform(patch(path).header(AUTH, TOKEN).contentType(APPLICATION_JSON).content("{\"title\":null}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("title"));
    }

    @ParameterizedTest
    @ValueSource(strings = {ROOT + "/0", ROOT + "/-2", ROOT + "/abc", ROOT + "/9223372036854775808",
            MODULES + "/0", LESSONS + "/invalid", ROOT + "?size=101", ROOT + "?page=-1",
            ROOT + "?page=0&page=1", ROOT + "?size=2147483648", ROOT + "?sortBy=instructor.id",
            ROOT + "?sortDirection=up", ROOT + "?status=DRAFT", ROOT + "/my?status=OTHER"})
    void invalidPathsAndQueryOptionsReturn400(String path) throws Exception {
        mvc.perform(get(path).header(AUTH, TOKEN)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(courses);
    }

    @Test
    void offsetOverflowReturnsFieldErrorBeforeRepositoryAccess() throws Exception {
        login(STUDENT);
        for (String path : List.of(ROOT, ROOT + "/enrolled")) {
            mvc.perform(get(path).header(AUTH, TOKEN).param("page", "2147483647"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("page"));
        }
        verifyNoInteractions(courses, enrollments);
    }

    @ParameterizedTest
    @ValueSource(strings = {ROOT, MODULES, LESSONS})
    void rejectsDecodedNullCharacterInCreateAndPatch(String path) throws Exception {
        String field = path.equals(LESSONS) ? "content" : "description";
        String required = path.equals(ROOT) ? "\"courseCode\":\"SE101\"" : "\"sortOrder\":1";
        String invalid = "\"" + field + "\":\"before\\u0000after\"";
        String body = "{\"title\":\"Intro\"," + required + "," + invalid + "}";
        String item = path.equals(ROOT) ? C : path.equals(MODULES) ? M : L;
        mvc.perform(post(path).header(AUTH, TOKEN).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(patch(item).header(AUTH, TOKEN).contentType(APPLICATION_JSON).content("{" + invalid + "}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        verifyNoInteractions(courses, modules, lessons);
    }

    @Test
    void enrolledFilterExcludesCancelled() throws Exception {
        login(STUDENT);
        mvc.perform(get(ROOT + "/enrolled?enrollmentStatus=CANCELLED").header(AUTH, TOKEN))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(enrollments);
    }

    @Test
    void adminFilterAndSortAreForwarded() throws Exception {
        login(ADMIN);
        var page = PageRequest.of(1, 5, Sort.Direction.ASC, "title", "id");
        when(courses.findAllByInstructor_IdAndStatusAndTitleContainingIgnoreCase(1L, DRAFT, "Intro", page))
                .thenReturn(new PageImpl<>(List.of(course), page, 6));
        mvc.perform(get(ADMIN_LIST + "?instructorId=1&status=DRAFT&search=Intro&page=1&size=5"
                        + "&sortBy=title&sortDirection=asc").header(AUTH, TOKEN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page").value(1));
    }

    @Test
    void lifecycleRejectsBodiesAndProtectsFinalLesson() throws Exception {
        mvc.perform(post(C + "/publish").header(AUTH, TOKEN).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        course.setStatus(PUBLISHED);
        lesson.setPublished(true);
        when(lessons.countByCourse_IdAndPublishedTrue(10L)).thenReturn(1L);
        mvc.perform(post(L + "/unpublish").header(AUTH, TOKEN))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_RESOURCE_STATE"));
    }

    @Test
    void unauthorizedLearningContentIsConcealed() throws Exception {
        login(STUDENT);
        course.setStatus(PUBLISHED);
        mvc.perform(get(L).header(AUTH, TOKEN)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        verifyNoInteractions(lessons);
    }
}
