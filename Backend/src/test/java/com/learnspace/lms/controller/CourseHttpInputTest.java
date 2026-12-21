package com.learnspace.lms.controller;

import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.exception.InvalidRequestException;
import com.learnspace.lms.exception.RequestValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.util.LinkedMultiValueMap;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CourseHttpInputTest {

    @Test
    void preservesUnicodeAndRejectsMalformedUtf8() {
        String body = "{\"title\":\"Résumé\"}";
        assertEquals(body, CourseHttpInput.json(body.getBytes(StandardCharsets.UTF_8)));
        assertThrows(InvalidRequestException.class, () -> CourseHttpInput.json(new byte[]{(byte) 0xc3}));
    }

    @Test
    void bodylessActionsRejectEvenWhitespace() {
        CourseHttpInput.requireEmpty(null);
        CourseHttpInput.requireEmpty(new byte[0]);
        assertThrows(InvalidRequestException.class, () -> CourseHttpInput.requireEmpty(new byte[]{32}));
    }

    @Test
    void acceptsPositiveLongBoundaries() {
        assertEquals(1L, CourseHttpInput.id("lessonId", "1"));
        assertEquals(Long.MAX_VALUE, CourseHttpInput.id("lessonId", Long.toString(Long.MAX_VALUE)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "+1", "-1", "0", "1.0", " 1", "9223372036854775808"})
    void invalidIdentifierPreservesFieldName(String value) {
        var error = assertThrows(RequestValidationException.class, () -> CourseHttpInput.id("moduleId", value));
        assertEquals("moduleId", error.getFieldErrors().getFirst().field());
    }

    @Test
    void filtersAreScopedToEachListing() {
        var params = new LinkedMultiValueMap<String, String>();
        params.add("status", "ARCHIVED");
        params.add("instructorId", "42");
        assertThrows(RequestValidationException.class, () -> CourseListQuery.parse(params, "status"));
        var query = CourseListQuery.parse(params, "status", "instructorId");
        assertEquals(42L, query.instructorId());
        assertEquals(CourseStatus.ARCHIVED, query.status());
        assertNull(query.page());
        assertNull(query.size());
    }

    @Test
    void searchRejectsNullCharacterButAllowsLiteralEscapeText() {
        var params = new LinkedMultiValueMap<String, String>();
        params.set("search", "a\0b");
        var error = assertThrows(RequestValidationException.class, () -> CourseListQuery.parse(params));
        assertEquals("search", error.getFieldErrors().getFirst().field());
        params.set("search", "a\\u0000b");
        assertEquals("a\\u0000b", CourseListQuery.parse(params).search());
    }

    @Test
    void duplicateParametersAreRejectedEvenForIdenticalValues() {
        var params = new LinkedMultiValueMap<String, String>();
        params.add("search", "Java");
        params.add("search", "Java");
        assertThrows(RequestValidationException.class, () -> CourseListQuery.parse(params));
    }
}
