package com.learnspace.lms.service;

import com.learnspace.lms.dto.course.CreateCourseRequest;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.*;
import com.learnspace.lms.mapper.CourseMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.LessonRepository;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.validation.RequestDtoValidator;
import com.learnspace.lms.validation.json.CourseRequestParser;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseServiceTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private final CourseRepository courses = mock(CourseRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final CourseService service = new CourseService(courses, users, enrollments, lessons,
            new CourseAccessService(enrollments), new RequestDtoValidator(FACTORY.getValidator()),
            new CourseMapper());
    private final User owner = user(1L);
    private final User other = user(2L);
    private final Course course = new Course(owner, "SE101", "Intro");
    private final CreateCourseRequest create = new CreateCourseRequest(
            " se101 ", "Intro", "Overview", "https://example.org/img");
    private final PageRequest page = PageRequest.of(0, 20, Sort.Direction.DESC, "createdAt", "id");

    @BeforeEach
    void setUp() {
        login(owner, INSTRUCTOR);
        persisted(course);
        when(courses.lockOwnedCourse(10L, 1L)).thenReturn(Optional.of(course));
        when(users.findById(1L)).thenReturn(Optional.of(owner));
        when(courses.saveAndFlush(any(Course.class))).thenAnswer(call -> persisted(call.getArgument(0)));
    }

    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @Test
    void createsNormalizedDraftOwnedByPrincipal() {
        var response = service.createCourse(create);
        assertEquals(1L, response.instructor().id());
        assertEquals(DRAFT, response.status());
        assertEquals("SE101", response.courseCode());
        assertEquals("Overview", response.description());
        assertEquals(create.thumbnailUrl(), response.thumbnailUrl());
        verify(courses).hasCodeConflict("SE101", null);
    }

    @Test
    void rejectsDuplicateBeforeSaving() {
        when(courses.hasCodeConflict("SE101", null)).thenReturn(true);
        assertThrows(DuplicateCourseCodeException.class, () -> service.createCourse(create));
        verify(courses, never()).saveAndFlush(any());
    }

    @Test
    void translatesConcurrentUniqueViolation() {
        var failure = integrity("23505", "uk_courses_course_code");
        doThrow(failure).when(courses).saveAndFlush(any());
        var error = assertThrows(DuplicateCourseCodeException.class, () -> service.createCourse(create));
        assertSame(failure, error.getCause());
    }

    @Test
    void preservesUnrelatedDatabaseFailures() {
        var failure = integrity("23505", "other_unique");
        doThrow(failure).when(courses).saveAndFlush(any());
        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
                () -> service.createCourse(create)));
        doThrow(failure).when(courses).flush();
        assertSame(failure, assertThrows(DataIntegrityViolationException.class,
                () -> service.deleteCourse(10L)));
    }

    @Test
    void partialUpdatePreservesOwnershipStatusAndOmittedFields() {
        course.setDescription("Old");
        course.setThumbnailUrl("https://example.org/img");
        course.setStatus(PUBLISHED);
        var result = service.updateCourse(10L, CourseRequestParser.parseUpdate("""
                {"description":null,"courseCode":" se102 ","title":" New "}
                """));
        verify(courses).hasCodeConflict("SE102", 10L);
        assertEquals("SE102", result.courseCode());
        assertEquals("New", result.title());
        assertNull(result.description());
        assertEquals("https://example.org/img", result.thumbnailUrl());
        assertEquals(PUBLISHED, result.status());
        assertEquals(1L, result.instructor().id());
    }

    @Test
    void unchangedCodeDoesNotConflictWithItself() {
        var result = service.updateCourse(10L, CourseRequestParser.parseUpdate("""
                {"courseCode":"se101"}
                """));
        assertEquals("SE101", result.courseCode());
        verify(courses, never()).hasCodeConflict(any(), any());
    }

    @Test
    void rejectsDuplicateUpdateBeforeMutation() {
        when(courses.hasCodeConflict("OTHER", 10L)).thenReturn(true);
        var patch = CourseRequestParser.parseUpdate("""
                {"courseCode":"other","title":"Changed"}
                """);
        assertThrows(DuplicateCourseCodeException.class, () -> service.updateCourse(10L, patch));
        assertEquals("Intro", course.getTitle());
        assertEquals("SE101", course.getCourseCode());
        verify(courses, never()).saveAndFlush(any());
    }

    @Test
    void rejectsInvalidCreateAndExplicitNullTitle() {
        var invalid = new CreateCourseRequest("?", " ", null, null);
        assertThrows(RequestValidationException.class, () -> service.createCourse(invalid));
        var patch = CourseRequestParser.parseUpdate("""
                {"title":null}
                """);
        assertThrows(RequestValidationException.class, () -> service.updateCourse(10L, patch));
        verify(courses, never()).saveAndFlush(any());
    }

    @Test
    void locksBeforeCountingPublishedLessonsAndFlushing() {
        when(lessons.countByCourse_IdAndPublishedTrue(10L)).thenReturn(1L);
        assertEquals(PUBLISHED, service.publishCourse(10L).status());
        var order = inOrder(courses, lessons);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(lessons).countByCourse_IdAndPublishedTrue(10L);
        order.verify(courses).saveAndFlush(course);
        assertThrows(InvalidResourceStateException.class, () -> service.publishCourse(10L));
    }

    @Test
    void draftNeedsPublishedLessonAndCannotSkipToArchived() {
        assertThrows(InvalidResourceStateException.class, () -> service.publishCourse(10L));
        assertThrows(InvalidResourceStateException.class, () -> service.archiveCourse(10L));
        assertEquals(DRAFT, course.getStatus());
        verify(courses, never()).saveAndFlush(any());
    }

    @Test
    void archiveIsTerminal() {
        course.setStatus(PUBLISHED);
        assertEquals(ARCHIVED, service.archiveCourse(10L).status());
        var patch = CourseRequestParser.parseUpdate("""
                {"title":"Changed"}
                """);
        assertThrows(InvalidResourceStateException.class, () -> service.archiveCourse(10L));
        assertThrows(InvalidResourceStateException.class, () -> service.updateCourse(10L, patch));
        assertThrows(InvalidResourceStateException.class, () -> service.publishCourse(10L));
        assertThrows(InvalidResourceStateException.class, () -> service.deleteCourse(10L));
        verify(courses, times(1)).saveAndFlush(course);
        verify(courses, never()).delete(any());
    }

    @Test
    void deletesOnlyAfterLockAndDependencyCheck() {
        service.deleteCourse(10L);
        var order = inOrder(courses);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(courses).hasDeletionDependencies(10L);
        order.verify(courses).delete(course);
        order.verify(courses).flush();
    }

    @Test
    void blocksReferencedDraftAndPublishedCourse() {
        when(courses.hasDeletionDependencies(10L)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> service.deleteCourse(10L));
        course.setStatus(PUBLISHED);
        assertThrows(InvalidResourceStateException.class, () -> service.deleteCourse(10L));
        verify(courses, never()).delete(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"fk_modules_course", "fk_enrollments_course",
            "fk_assignments_course", "fk_study_plans_course"})
    void translatesKnownForeignKeyRaces(String name) {
        var failure = integrity("23503", name);
        doThrow(failure).when(courses).flush();
        assertSame(failure, assertThrows(ResourceConflictException.class,
                () -> service.deleteCourse(10L)).getCause());
    }

    @Test
    void nonOwnerAndMissingResourcesAreConcealed() {
        login(other, INSTRUCTOR);
        assertThrows(ResourceNotFoundException.class, () -> service.publishCourse(10L));
        verify(courses).lockOwnedCourse(10L, 2L);
        assertThrows(ResourceNotFoundException.class, () -> service.getCourse(999L));
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        assertThrows(ResourceNotFoundException.class, () -> service.getCourse(10L));
        verifyNoInteractions(lessons);
    }

    @Test
    void studentNeedsEnrollmentForArchivedDetails() {
        login(other, STUDENT);
        course.setStatus(ARCHIVED);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        assertThrows(ResourceNotFoundException.class, () -> service.getCourse(10L));
        when(enrollments.findByStudent_IdAndCourse_Id(2L, 10L))
                .thenReturn(Optional.of(new Enrollment(other, course)));
        assertEquals(ARCHIVED, service.getCourse(10L).status());
    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"ADMIN", "STUDENT"})
    void nonInstructorsCannotCreateOrLockCourses(RoleName role) {
        login(owner, role);
        assertThrows(AccessDeniedException.class, () -> service.createCourse(create));
        assertThrows(AccessDeniedException.class, () -> service.deleteCourse(10L));
        verifyNoInteractions(courses, users);
    }

    @Test
    void invalidIdsAndPageOptionsFailBeforeLookup() {
        assertThrows(RequestValidationException.class, () -> service.getCourse(0L));
        assertThrows(RequestValidationException.class, () -> service.deleteCourse(-1L));
        assertThrows(RequestValidationException.class, () -> service.publishCourse(null));
        assertThrows(RequestValidationException.class, () -> service.getCatalog(null, 0, 101, null, null));
        login(other, ADMIN);
        assertThrows(RequestValidationException.class,
                () -> service.getAdminCourses(-1L, null, null, null, null, null, null));
        verifyNoInteractions(courses);
    }

    @Test
    void catalogAlwaysScopesToPublished() {
        course.setStatus(PUBLISHED);
        var results = new PageImpl<>(List.of(course), page, 32);
        when(courses.findAllByStatus(PUBLISHED, page)).thenReturn(results);
        when(courses.findAllByStatusAndTitleContainingIgnoreCase(PUBLISHED, "intro", page))
                .thenReturn(results);
        assertEquals(32, service.getCatalog(" ", null, null, null, null).totalElements());
        assertEquals("Intro", service.getCatalog(" intro ", 0, 20, "createdAt", "desc")
                .content().getFirst().title());
    }

    @Test
    void instructorQueriesAlwaysUsePrincipal() {
        var results = new PageImpl<>(List.of(course), page, 1);
        when(courses.findAllByInstructor_Id(1L, page)).thenReturn(results);
        when(courses.findAllByInstructor_IdAndStatus(1L, DRAFT, page)).thenReturn(results);
        when(courses.findAllByInstructor_IdAndTitleContainingIgnoreCase(1L, "x", page)).thenReturn(results);
        when(courses.findAllByInstructor_IdAndStatusAndTitleContainingIgnoreCase(1L, DRAFT, "x", page))
                .thenReturn(results);
        for (var status : new com.learnspace.lms.enums.CourseStatus[]{null, DRAFT}) {
            for (String search : List.of("", "x")) {
                assertEquals(1, service.getMyCourses(status, search, null, null, null, null).totalElements());
            }
        }
    }

    @Test
    void onlyAdminsCanQueryAcrossOwners() {
        assertThrows(AccessDeniedException.class,
                () -> service.getAdminCourses(null, null, null, null, null, null, null));
        login(other, ADMIN);
        var results = new PageImpl<>(List.of(course), page, 1);
        when(courses.findAll(page)).thenReturn(results);
        when(courses.findAllByTitleContainingIgnoreCase("Intro", page)).thenReturn(results);
        when(courses.findAllByInstructor_IdAndStatusAndTitleContainingIgnoreCase(1L, DRAFT, "Intro", page))
                .thenReturn(results);
        assertEquals(1, service.getAdminCourses(null, null, null, null, null, null, null).totalElements());
        assertEquals(1, service.getAdminCourses(null, null, "Intro", null, null, null, null).totalElements());
        assertEquals(1, service.getAdminCourses(1L, DRAFT, "Intro", null, null, null, null).totalElements());
    }

    @Test
    void enrolledListingsAlwaysRestrictStudentAndBothStatuses() {
        login(other, STUDENT);
        course.setStatus(PUBLISHED);
        var states = Set.of(PUBLISHED, ARCHIVED);
        var sorted = PageRequest.of(0, 20, Sort.Direction.ASC, "course.title", "course.id");
        var results = new PageImpl<>(List.of(new Enrollment(other, course)), sorted, 1);
        when(enrollments.findAllByStudent_IdAndStatusInAndCourse_StatusIn(
                2L, Set.of(ACTIVE, COMPLETED), states, sorted)).thenReturn(results);
        when(enrollments.findAllByStudent_IdAndStatusInAndCourse_StatusInAndCourse_TitleContainingIgnoreCase(
                2L, Set.of(ACTIVE), states, "Intro", sorted)).thenReturn(results);
        assertEquals(10L, service.getEnrolledCourses(null, null, 0, 20, "title", "asc")
                .content().getFirst().id());
        assertEquals(1, service.getEnrolledCourses(ACTIVE, "Intro", 0, 20, "title", "asc").totalElements());
        assertThrows(RequestValidationException.class,
                () -> service.getEnrolledCourses(CANCELLED, null, 0, 20, "title", "asc"));
    }

    private static Course persisted(Course value) {
        ReflectionTestUtils.setField(value, "id", 10L);
        ReflectionTestUtils.setField(value, "createdAt", Instant.EPOCH);
        ReflectionTestUtils.setField(value, "updatedAt", Instant.EPOCH.plusSeconds(1));
        return value;
    }

    private static User user(long id) {
        User user = new User("Test", "User", "user" + id + "@example.org", "unused");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static void login(User user, RoleName role) {
        var principal = new CustomUserDetails(user, Set.of(role));
        principal.eraseCredentials();
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }

    private static DataIntegrityViolationException integrity(String state, String name) {
        return new DataIntegrityViolationException("database failure",
                new ConstraintViolationException("constraint", new SQLException("conflict", state), name));
    }
}
