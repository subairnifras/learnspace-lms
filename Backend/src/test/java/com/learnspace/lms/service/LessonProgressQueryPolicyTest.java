package com.learnspace.lms.service;

import com.learnspace.lms.dto.progress.LessonProgressResponse.State;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.service.LessonProgressQueryPolicy.Listing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static com.learnspace.lms.service.LessonProgressQueryPolicy.*;
import static com.learnspace.lms.service.LessonProgressQueryPolicy.Listing.*;
import static org.junit.jupiter.api.Assertions.*;

class LessonProgressQueryPolicyTest {

    @Test
    void lessonBreakdownPreservesRepositoryOrder() {
        assertEquals(PageRequest.of(0, 20), pageRequest(LESSONS, null, null, null, null));
        invalid("sortBy", () -> pageRequest(LESSONS, null, null, "lessonId", null));
        invalid("sortDirection", () -> pageRequest(LESSONS, null, null, null, "asc"));
    }

    @Test
    void acceptsMaximumOffsetAndSize() {
        assertEquals(Integer.MAX_VALUE, pageRequest(MY, Integer.MAX_VALUE, 1, null, null).getOffset());
        assertEquals(2147483600L, pageRequest(ADMIN, 21474836, 100, null, null).getOffset());
    }

    @ParameterizedTest
    @CsvSource({"-1,1,page", "0,0,size", "0,101,size", "21474837,100,page", "2147483647,2,page"})
    void rejectsInvalidPage(int page, int size, String field) {
        invalid(field, () -> pageRequest(STUDENTS, page, size, null, null));
    }

    @ParameterizedTest
    @EnumSource(value = Listing.class, names = {"MY", "ADMIN"})
    void mostRecentFirstByDefault(Listing listing) {
        assertEquals(PageRequest.of(0, 20, Sort.by(Sort.Order.desc("lastAccessedAt").nullsLast(),
                Sort.Order.desc("enrollmentId"))), pageRequest(listing, null, null, null, null));
    }

    @Test
    void independentDefaultsAndSameDirectionTieBreaker() {
        assertEquals(Sort.by("studentId", "enrollmentId"),
                pageRequest(STUDENTS, 0, 20, null, null).getSort());
        assertEquals(Sort.by("studentId", "enrollmentId").descending(),
                pageRequest(STUDENTS, 0, 20, null, "desc").getSort());
        assertEquals(Sort.by("progressPercent", "enrollmentId"),
                pageRequest(STUDENTS, 0, 20, "progressPercent", null).getSort());
        assertEquals(Sort.by("courseTitle", "enrollmentId").descending(),
                pageRequest(MY, 0, 20, "courseTitle", null).getSort());
    }

    @ParameterizedTest
    @EnumSource(value = Listing.class, names = {"MY", "ADMIN", "STUDENTS"})
    void bothDirectionsKeepMissingActivityLast(Listing listing) {
        for (String direction : new String[]{"asc", "desc"}) {
            var sort = pageRequest(listing, 0, 20, "lastAccessedAt", direction).getSort();
            var order = Sort.Direction.fromString(direction);
            assertEquals(Sort.by(new Sort.Order(order, "lastAccessedAt").nullsLast(),
                    new Sort.Order(order, "enrollmentId")), sort);
        }
    }

    @ParameterizedTest
    @CsvSource({"MY,courseCode", "MY,progressPercent", "ADMIN,studentId", "ADMIN,courseTitle",
            "ADMIN,courseCode", "ADMIN,progressPercent", "STUDENTS,studentId"})
    void mapsOnlySupportedProjectionAliases(Listing listing, String field) {
        assertEquals(Sort.by(field, "enrollmentId"), pageRequest(listing, 0, 1, field, "asc").getSort());
    }

    @ParameterizedTest
    @CsvSource({"MY,studentId", "STUDENTS,courseTitle", "STUDENTS,courseCode", "ADMIN,student.email",
            "ADMIN,enrollmentId", "ADMIN,progressPercent desc", "MY,CourseCode"})
    void rejectsUnsupportedSorts(Listing listing, String field) {
        invalid("sortBy", () -> pageRequest(listing, 0, 20, field, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ASC", "desc ", "ascending"})
    void rejectsInvalidDirections(String direction) {
        invalid("sortDirection", () -> pageRequest(MY, null, null, null, direction));
    }

    @Test
    void exactStateAndStatusFiltersOnly() {
        assertNull(state(null));
        assertNull(enrollmentStatus(null));
        for (State value : State.values()) {
            assertEquals(value, state(value.name()));
        }
        assertEquals(EnrollmentStatus.ACTIVE, enrollmentStatus("ACTIVE"));
        assertEquals(EnrollmentStatus.COMPLETED, enrollmentStatus("COMPLETED"));
        invalid("state", () -> state("ACTIVE"));
        invalid("state", () -> state("in_progress"));
        invalid("enrollmentStatus", () -> enrollmentStatus("CANCELLED"));
        invalid("enrollmentStatus", () -> enrollmentStatus("ACTIVE "));
    }

    private void invalid(String field, Executable action) {
        var error = assertThrows(RequestValidationException.class, action);
        assertEquals(field, error.getFieldErrors().getFirst().field());
    }
}
