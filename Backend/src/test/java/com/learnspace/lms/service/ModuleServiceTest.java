package com.learnspace.lms.service;

import com.learnspace.lms.dto.module.CreateModuleRequest;
import com.learnspace.lms.entity.Course;
import com.learnspace.lms.entity.Enrollment;
import com.learnspace.lms.entity.Module;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.exception.*;
import com.learnspace.lms.mapper.ModuleMapper;
import com.learnspace.lms.repository.CourseRepository;
import com.learnspace.lms.repository.EnrollmentRepository;
import com.learnspace.lms.repository.LessonRepository;
import com.learnspace.lms.repository.ModuleRepository;
import com.learnspace.lms.validation.RequestDtoValidator;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import com.learnspace.lms.security.CustomUserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.learnspace.lms.enums.CourseStatus.*;
import static com.learnspace.lms.enums.RoleName.*;
import static com.learnspace.lms.validation.json.ModuleRequestParser.parseUpdate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ModuleServiceTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private final CourseRepository courses = mock(CourseRepository.class);
    private final ModuleRepository modules = mock(ModuleRepository.class);
    private final LessonRepository lessons = mock(LessonRepository.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final ModuleService service = new ModuleService(courses, modules, lessons,
            new CourseAccessService(enrollments), new RequestDtoValidator(FACTORY.getValidator()),
            new ModuleMapper());
    private final User owner = user(1L);
    private final User other = user(2L);
    private final Course course = new Course(owner, "SE101", "Engineering");
    private final Module module = new Module(course, "Intro", 1);
    private final CreateModuleRequest create = new CreateModuleRequest(" Intro ", "Overview", 1);

    @BeforeEach
    void setUp() {
        login(owner, INSTRUCTOR);
        ReflectionTestUtils.setField(course, "id", 10L);
        module.setDescription("Original");
        persisted(module, 20L);
        when(courses.findById(10L)).thenReturn(Optional.of(course));
        when(courses.lockOwnedCourse(10L, 1L)).thenReturn(Optional.of(course));
        when(modules.findByIdAndCourse_Id(20L, 10L)).thenReturn(Optional.of(module));
        when(modules.saveAndFlush(any(Module.class))).thenAnswer(call -> persisted(call.getArgument(0), 20L));
    }

    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "PUBLISHED"})
    void createsUnderLockedParent(CourseStatus status) {
        course.setStatus(status);
        var result = service.createModule(10L, create);
        assertEquals(10L, result.courseId());
        assertEquals("Intro", result.title());
        assertEquals("Overview", result.description());
        assertEquals(1, result.sortOrder());
        var order = inOrder(courses, modules);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(modules).existsByCourse_IdAndSortOrder(10L, 1);
        order.verify(modules).saveAndFlush(any(Module.class));
    }

    @Test
    void duplicateCreateDoesNotPersist() {
        when(modules.existsByCourse_IdAndSortOrder(10L, 1)).thenReturn(true);
        assertThrows(ResourceConflictException.class, () -> service.createModule(10L, create));
        verify(modules, never()).saveAndFlush(any());
    }

    @Test
    void patchPreservesParentAndOmittedFieldsAndClearsDescription() {
        var result = service.updateModule(10L, 20L, parseUpdate("""
                {"description":null,"sortOrder":2}
                """));
        assertNull(result.description());
        assertEquals("Intro", result.title());
        assertEquals(2, result.sortOrder());
        assertSame(course, module.getCourse());
        var order = inOrder(courses, modules);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(modules).findByIdAndCourse_Id(20L, 10L);
        order.verify(modules).existsByCourse_IdAndSortOrderAndIdNot(10L, 2, 20L);
        order.verify(modules).saveAndFlush(module);
    }

    @Test
    void unchangedOrderAndNewTitlePreserveDescription() {
        var result = service.updateModule(10L, 20L, parseUpdate("""
                {"title":" New ","sortOrder":1}
                """));
        assertEquals("New", result.title());
        assertEquals("Original", result.description());
        verify(modules, never()).existsByCourse_IdAndSortOrderAndIdNot(anyLong(), anyInt(), anyLong());
    }

    @Test
    void conflictingOrderDoesNotPartiallyApplyPatch() {
        when(modules.existsByCourse_IdAndSortOrderAndIdNot(10L, 2, 20L)).thenReturn(true);
        var patch = parseUpdate("""
                {"title":"Changed","sortOrder":2}
                """);
        assertThrows(ResourceConflictException.class, () -> service.updateModule(10L, 20L, patch));
        assertEquals("Intro", module.getTitle());
        assertEquals(1, module.getSortOrder());
        verify(modules, never()).saveAndFlush(any());
    }

    @Test
    void validatesRequestsBeforeMutation() {
        var invalid = new CreateModuleRequest(" ", null, 0);
        assertThrows(RequestValidationException.class, () -> service.createModule(10L, invalid));
        var patch = parseUpdate("""
                {"sortOrder":null}
                """);
        assertThrows(RequestValidationException.class, () -> service.updateModule(10L, 20L, patch));
        verify(modules, never()).saveAndFlush(any());
    }

    @Test
    void rejectsInvalidIdentifiersBeforeQuerying() {
        assertThrows(RequestValidationException.class, () -> service.getModules(0L));
        assertThrows(RequestValidationException.class, () -> service.getModule(10L, null));
        assertThrows(RequestValidationException.class, () -> service.deleteModule(10L, -1L));
        assertThrows(RequestValidationException.class, () -> service.createModule(null, create));
        verifyNoInteractions(courses, modules, lessons);
    }

    @Test
    void deletesEmptyModuleAfterParentLockAndDependencyCheck() {
        service.deleteModule(10L, 20L);
        var order = inOrder(courses, modules, lessons);
        order.verify(courses).lockOwnedCourse(10L, 1L);
        order.verify(modules).findByIdAndCourse_Id(20L, 10L);
        order.verify(lessons).countByModule_Id(20L);
        order.verify(modules).delete(module);
        order.verify(modules).flush();
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"DRAFT", "PUBLISHED"})
    void anyLessonBlocksDeletion(CourseStatus status) {
        course.setStatus(status);
        when(lessons.countByModule_Id(20L)).thenReturn(1L);
        assertThrows(ResourceConflictException.class, () -> service.deleteModule(10L, 20L));
        verify(modules, never()).delete(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"fk_lessons_module", "fk_lessons_module_course"})
    void knownLessonConstraintConflictsAreTranslated(String name) {
        var error = integrity("23503", name);
        doThrow(error).when(modules).flush();
        assertSame(error, assertThrows(ResourceConflictException.class,
                () -> service.deleteModule(10L, 20L)).getCause());
    }

    @Test
    void translatesOnlyKnownOrderConflict() {
        var error = integrity("23505", "uk_modules_course_sort_order");
        doThrow(error).when(modules).saveAndFlush(any());
        assertSame(error, assertThrows(ResourceConflictException.class,
                () -> service.createModule(10L, create)).getCause());
    }

    @Test
    void preservesUnrelatedConstraintFailures() {
        var wrongState = integrity("23503", "uk_modules_course_sort_order");
        doThrow(wrongState).when(modules).saveAndFlush(any());
        assertSame(wrongState, assertThrows(DataIntegrityViolationException.class,
                () -> service.createModule(10L, create)));
        var unknown = integrity("23503", "other");
        doThrow(unknown).when(modules).flush();
        assertSame(unknown, assertThrows(DataIntegrityViolationException.class,
                () -> service.deleteModule(10L, 20L)));
    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"ADMIN", "STUDENT"})
    void nonInstructorsCannotWrite(RoleName role) {
        login(owner, role);
        denyWrites(AccessDeniedException.class);
        verifyNoInteractions(courses);
    }

    @Test
    void otherInstructorCannotReadOrWritePublishedModules() {
        course.setStatus(PUBLISHED);
        login(other, INSTRUCTOR);
        denyReads();
        denyWrites(ResourceNotFoundException.class);
        verify(courses, times(3)).lockOwnedCourse(10L, 2L);
    }

    @Test
    void archivedCoursesAreReadOnlyForOwners() {
        course.setStatus(ARCHIVED);
        denyWrites(InvalidResourceStateException.class);
        assertEquals(20L, service.getModule(10L, 20L).id());
    }

    @Test
    void missingCourseAndWrongParentAreConcealed() {
        assertThrows(ResourceNotFoundException.class, () -> service.getModules(999L));
        assertThrows(ResourceNotFoundException.class, () -> service.getModule(10L, 21L));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteModule(10L, 21L));
        var patch = parseUpdate("""
                {"title":"New"}
                """);
        assertThrows(ResourceNotFoundException.class, () -> service.updateModule(10L, 21L, patch));
        verifyNoInteractions(lessons);
        verify(modules, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"INSTRUCTOR", "ADMIN"})
    void ownerAndAdministratorSeeAllDraftModulesInRepositoryOrder(RoleName role) {
        login(role == ADMIN ? other : owner, role);
        Module next = persisted(new Module(course, "Next", 2), 21L);
        when(modules.findAllByCourse_IdOrderBySortOrderAsc(10L)).thenReturn(List.of(module, next));
        var results = service.getModules(10L);
        assertEquals(2, results.size());
        assertEquals("Intro", results.getFirst().title());
        assertEquals("Next", results.getLast().title());
        assertEquals(20L, service.getModule(10L, 20L).id());
        verifyNoInteractions(enrollments);
    }

    @ParameterizedTest
    @EnumSource(value = CourseStatus.class, names = {"PUBLISHED", "ARCHIVED"})
    void studentsUsePublishedLessonScopeForBothReadPaths(CourseStatus status) {
        course.setStatus(status);
        login(other, STUDENT);
        Enrollment enrollment = new Enrollment(other, course);
        when(enrollments.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(enrollment));
        assertTrue(service.getModules(10L).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> service.getModule(10L, 20L));
        when(modules.findStudentModules(10L)).thenReturn(List.of(module));
        when(modules.findStudentModule(10L, 20L)).thenReturn(Optional.of(module));
        assertEquals(20L, service.getModule(10L, 20L).id());
        enrollment.complete();
        assertEquals(20L, service.getModules(10L).getFirst().id());
        verify(modules, never()).findByIdAndCourse_Id(anyLong(), anyLong());
        verify(modules, never()).findAllByCourse_IdOrderBySortOrderAsc(anyLong());
    }

    @Test
    void studentsCannotReadDraftOrIneligibleModules() {
        login(other, STUDENT);
        denyReads();
        course.setStatus(PUBLISHED);
        denyReads();
        Enrollment cancelled = new Enrollment(other, course);
        cancelled.cancel();
        when(enrollments.findByStudent_IdAndCourse_Id(2L, 10L)).thenReturn(Optional.of(cancelled));
        denyReads();
    }

    private void denyReads() {
        assertThrows(ResourceNotFoundException.class, () -> service.getModules(10L));
        assertThrows(ResourceNotFoundException.class, () -> service.getModule(10L, 20L));
        verifyNoInteractions(modules);
    }

    private void denyWrites(Class<? extends RuntimeException> expected) {
        var patch = parseUpdate("""
                {"title":"Changed"}
                """);
        assertThrows(expected, () -> service.createModule(10L, create));
        assertThrows(expected, () -> service.updateModule(10L, 20L, patch));
        assertThrows(expected, () -> service.deleteModule(10L, 20L));
        verifyNoInteractions(modules, lessons);
    }

    private static Module persisted(Module module, long id) {
        ReflectionTestUtils.setField(module, "id", id);
        ReflectionTestUtils.setField(module, "createdAt", Instant.EPOCH);
        ReflectionTestUtils.setField(module, "updatedAt", Instant.EPOCH.plusSeconds(1));
        return module;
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
