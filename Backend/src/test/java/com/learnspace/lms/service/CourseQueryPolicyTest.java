package com.learnspace.lms.service;

import com.learnspace.lms.exception.RequestValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static com.learnspace.lms.enums.EnrollmentStatus.*;
import static com.learnspace.lms.service.CourseQueryPolicy.*;
import static org.junit.jupiter.api.Assertions.*;

class CourseQueryPolicyTest {

    @Test
    void defaultsToNewestFirstWithStableTieBreaker() {
        assertEquals(PageRequest.of(0, 20, Sort.Direction.DESC, "createdAt", "id"),
                courses(null, null, null, null));
        assertEquals(PageRequest.of(0, 20, Sort.Direction.DESC, "course.createdAt", "course.id"),
                enrolled(null, null, null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"courseCode", "title", "createdAt", "updatedAt"})
    void mapsApprovedFieldsAndPreservesBoundarySizes(String field) {
        assertEquals(PageRequest.of(1, 1, Sort.Direction.ASC, field, "id"),
                courses(1, 1, field, "asc"));
        assertEquals(PageRequest.of(2, 100, Sort.Direction.DESC, "course." + field, "course.id"),
                enrolled(2, 100, field, "desc"));
    }

    @Test
    void idSortDoesNotRepeatTieBreaker() {
        assertEquals(Sort.by("id"), courses(0, 20, "id", "asc").getSort());
        assertEquals(Sort.by("course.id").descending(), enrolled(0, 20, "id", "desc").getSort());
    }

    @Test
    void acceptsMaximumJpaOffsetForBothListings() {
        assertEquals(Integer.MAX_VALUE, courses(Integer.MAX_VALUE, 1, null, null).getOffset());
        assertEquals(Integer.MAX_VALUE, enrolled(Integer.MAX_VALUE, 1, null, null).getOffset());
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 20, 100})
    void rejectsFirstPageBeyondJpaOffsetWithoutIntegerWraparound(int size) {
        int lastPage = Integer.MAX_VALUE / size;
        assertEquals((long) lastPage * size, courses(lastPage, size, null, null).getOffset());
        assertEquals((long) lastPage * size, enrolled(lastPage, size, null, null).getOffset());
        invalid("page", () -> courses(lastPage + 1, size, null, null));
        invalid("page", () -> enrolled(lastPage + 1, size, null, null));
    }

    @Test
    void rejectsInvalidPagination() {
        invalid("page", () -> courses(-1, 20, null, null));
        invalid("size", () -> enrolled(0, 0, null, null));
        invalid("size", () -> courses(0, -1, null, null));
        invalid("size", () -> enrolled(0, 101, null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "course.title", "instructor.id", "status", "title,id", "TITLE"})
    void rejectsNonAllowlistedSortProperties(String field) {
        invalid("sortBy", () -> courses(null, null, field, null));
        invalid("sortBy", () -> enrolled(null, null, field, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ASC", "ascending", "desc "})
    void rejectsInvalidDirections(String direction) {
        invalid("sortDirection", () -> courses(null, null, null, direction));
    }

    @Test
    void enrollmentFilterCanOnlyNarrowEligibleStatuses() {
        assertEquals(Set.of(ACTIVE, COMPLETED), enrollmentStatuses(null));
        assertEquals(Set.of(ACTIVE), enrollmentStatuses(ACTIVE));
        assertEquals(Set.of(COMPLETED), enrollmentStatuses(COMPLETED));
        invalid("enrollmentStatus", () -> enrollmentStatuses(CANCELLED));
    }

    private void invalid(String field, Executable action) {
        var error = assertThrows(RequestValidationException.class, action);
        assertEquals(field, error.getFieldErrors().getFirst().field());
    }
}
