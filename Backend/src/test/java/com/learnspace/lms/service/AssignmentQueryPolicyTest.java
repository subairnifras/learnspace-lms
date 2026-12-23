package com.learnspace.lms.service;

import com.learnspace.lms.exception.RequestValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Sort;
import org.springframework.util.LinkedMultiValueMap;

import java.time.Instant;

import static com.learnspace.lms.service.AssignmentQueryPolicy.*;
import static com.learnspace.lms.service.AssignmentQueryPolicy.Listing.*;
import static org.junit.jupiter.api.Assertions.*;

class AssignmentQueryPolicyTest {
    private static Query query(Listing listing, String... pairs) {
        var params = new LinkedMultiValueMap<String, String>();
        for (int i = 0; i < pairs.length; i += 2) {
            params.add(pairs[i], pairs[i + 1]);
        }
        return parse(listing, params);
    }

    @Test
    void defaultPageAndOrderAcrossRoutes() {
        for (Listing listing : Listing.values()) {
            var q = query(listing);
            assertEquals(0, q.page().getPageNumber());
            assertEquals(20, q.page().getPageSize());
            assertEquals(Sort.by("dueAt", "id"), q.page().getSort());
            assertNull(q.status());
            assertNull(q.courseId());
            assertNull(q.instructorId());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"id", "title", "dueAt", "maxMarks", "createdAt", "updatedAt"})
    void descendingOrderUsesUniqueTieBreaker(String field) {
        var sort = query(MY, "sortBy", field, "sortDirection", "desc").page().getSort();
        assertEquals((field.equals("id") ? Sort.by("id") : Sort.by(field, "id")).descending(), sort);
    }

    @Test
    void offsetLimitsAreCheckedBeforeMultiplication() {
        assertEquals(Integer.MAX_VALUE, query(COURSE, "page", "2147483647", "size", "1").page().getOffset());
        assertEquals(2147483600L, query(COURSE, "page", "21474836", "size", "100").page().getOffset());
        for (String page : new String[]{"21474837", "9223372036854775807", "9223372036854775808"}) {
            assertThrows(RequestValidationException.class, () -> query(MY, "page", page, "size", "100"));
        }
    }

    @ParameterizedTest
    @CsvSource({"COURSE,courseId,1", "COURSE,instructorId,1", "MY,instructorId,1", "MY,status,DRAFT",
            "UPCOMING,status,OPEN", "UPCOMING,instructorId,1", "ADMIN,status,open", "ADMIN,status,UNKNOWN",
            "ADMIN,sortBy,course.id", "MY,sortDirection,ASC", "COURSE,page,-1", "COURSE,size,101",
            "MY,size,0", "MY,page,+1", "ADMIN,courseId,0", "ADMIN,instructorId,9223372036854775808",
            "ADMIN,studentId,1", "MY,courseId,١", "MY,courseId,1.0"})
    void rejectsForbiddenOrMalformedFilters(Listing route, String field, String value) {
        assertThrows(RequestValidationException.class, () -> query(route, field, value));
    }

    @Test
    void rejectsDuplicatesUnknownKeysAndNullCharactersSafely() {
        assertThrows(RequestValidationException.class, () -> query(MY, "page", "0", "page", "0"));
        assertThrows(RequestValidationException.class, () -> query(MY, "search", "x\0"));
        var error = assertThrows(RequestValidationException.class, () -> query(MY, "private-key", "secret"));
        assertEquals("query", error.getFieldErrors().getFirst().field());
        assertFalse(error.getFieldErrors().toString().contains("secret"));
    }

    @Test
    void routeFiltersAndLiteralSearch() {
        var q = query(ADMIN, "courseId", "9223372036854775807", "instructorId", "5", "status", "DRAFT",
                "search", "  50%_  ");
        assertEquals(Long.MAX_VALUE, q.courseId());
        assertEquals(5L, q.instructorId());
        assertEquals("DRAFT", q.status());
        assertEquals("50%_", q.search());
        assertNull(query(COURSE, "search", "   ").search());
        assertEquals("DRAFT", query(COURSE, "status", "DRAFT").status());
        assertEquals("CLOSED", query(MY, "status", "CLOSED").status());
        assertEquals("OPEN", query(MY, "status", "OPEN").status());
        assertEquals(10L, query(UPCOMING, "courseId", "10").courseId());
    }

    @Test
    void allowsPastBoundsAndPreservesMicroseconds() {
        String start = "2000-01-01T00:00:00Z";
        String end = "2000-01-01T00:00:00.000001Z";
        var q = query(UPCOMING, "dueFrom", start, "dueTo", end);
        assertEquals(Instant.parse(start), q.dueFrom());
        assertEquals(Instant.parse(end), q.dueTo());
        for (String upper : new String[]{start, end}) {
            assertThrows(RequestValidationException.class, () -> query(MY, "dueFrom", end, "dueTo", upper));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2027-02-29T00:00:00Z", "2027-01-01T00:00:00+00:00",
            "2027-01-01T00:00:00.0000000Z", "2027-01-01T24:00:00Z", "2027-01-01T23:59:60Z",
            "2027-01-01T00:00:00z", "2027-01-01"})
    void rejectsNonContractDates(String value) {
        var error = assertThrows(RequestValidationException.class, () -> query(ADMIN, "dueFrom", value));
        assertEquals("dueFrom", error.getFieldErrors().getFirst().field());
    }
}
