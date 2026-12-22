package com.learnspace.lms.service;

import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.exception.RequestValidationException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static com.learnspace.lms.service.EnrollmentQueryPolicy.*;
import static org.junit.jupiter.api.Assertions.*;

class EnrollmentQueryPolicyTest {

    @Test
    void defaultsToNewestFirst() {
        assertEquals(PageRequest.of(0, 20, Sort.by("enrolledAt", "id").descending()),
                pageRequest(null, null, null, null));
    }

    @Test
    void acceptsBoundaryOffsetsAndSortsIdOnlyOnce() {
        assertEquals(PageRequest.of(Integer.MAX_VALUE, 1, Sort.by("id")),
                pageRequest(Integer.MAX_VALUE, 1, "id", "asc"));
        assertEquals(2147483600L, pageRequest(21474836, 100, null, null).getOffset());
    }

    @ParameterizedTest
    @CsvSource({"-1,1,page", "0,0,size", "0,101,size", "21474837,100,page", "2147483647,2,page"})
    void rejectsInvalidPage(int page, int size, String field) {
        invalid(field, () -> pageRequest(page, size, null, null));
    }

    @ParameterizedTest
    @CsvSource({"courseCode,course.courseCode", "courseTitle,course.title", "status,status", "enrolledAt,enrolledAt"})
    void mapsPublicNames(String field, String property) {
        assertEquals(Sort.by(property, "id"), pageRequest(null, null, field, "asc").getSort());
    }

    @ParameterizedTest
    @EnumSource(Sort.Direction.class)
    void completionNullsLastWithStableOrder(Sort.Direction direction) {
        String value = direction.isAscending() ? "asc" : "desc";
        assertEquals(Sort.by(new Sort.Order(direction, "completedAt").nullsLast(),
                new Sort.Order(direction, "id")), pageRequest(0, 10, "completedAt", value).getSort());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "course.title", "student.email", "id desc", "ID", "id,status"})
    void rejectsUnknownFields(String field) {
        invalid("sortBy", () -> pageRequest(null, null, field, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ASC", "desc ", "ascending"})
    void rejectsInvalidDirections(String direction) {
        invalid("sortDirection", () -> pageRequest(null, null, null, direction));
    }

    @Test
    void acceptsAllStatusesWithExactSpelling() {
        assertNull(status(null));
        for (EnrollmentStatus value : EnrollmentStatus.values()) {
            assertEquals(value, status(value.name()));
        }
        invalid("status", () -> status("active"));
        invalid("status", () -> status("ACTIVE "));
        invalid("status", () -> status(""));
    }

    @Test
    void preservesLiteralSearchAndRejectsNullCharactersBeforeTrimming() {
        assertNull(search(null));
        assertNull(search("  "));
        assertEquals("a%_b", search("  a%_b  "));
        invalid("search", () -> search("text\0"));
    }

    private void invalid(String field, Executable action) {
        var error = assertThrows(RequestValidationException.class, action);
        assertEquals(field, error.getFieldErrors().getFirst().field());
    }
}
