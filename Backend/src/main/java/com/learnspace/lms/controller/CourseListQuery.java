package com.learnspace.lms.controller;

import com.learnspace.lms.enums.CourseStatus;
import com.learnspace.lms.enums.EnrollmentStatus;
import org.springframework.util.MultiValueMap;

import java.util.Set;

import static com.learnspace.lms.controller.CourseHttpInput.*;

record CourseListQuery(String search, Integer page, Integer size, String sortBy,
                       String direction, Long instructorId, CourseStatus status,
                       EnrollmentStatus enrollmentStatus) {

    private static final Set<String> COMMON = Set.of("search", "page", "size", "sortBy", "sortDirection");

    static CourseListQuery parse(MultiValueMap<String, String> params, String... filters) {
        Set<String> allowed = Set.of(filters);
        params.forEach((field, values) -> {
            if (!COMMON.contains(field) && !allowed.contains(field)) {
                throw invalid("request", "Unsupported query parameter");
            }
            if (values.size() != 1 || values.getFirst() == null) {
                throw invalid(field, "Supply a single value");
            }
        });
        String instructor = params.getFirst("instructorId");
        String search = params.getFirst("search");
        if (search != null && search.indexOf('\0') >= 0) {
            throw invalid("search", "Search text cannot contain a null character");
        }
        return new CourseListQuery(search,
                number(params, "page"), number(params, "size"),
                params.getFirst("sortBy"), params.getFirst("sortDirection"),
                instructor == null ? null : id("instructorId", instructor),
                status(params, "status", CourseStatus.class),
                status(params, "enrollmentStatus", EnrollmentStatus.class));
    }

    private static Integer number(MultiValueMap<String, String> params, String field) {
        String value = params.getFirst(field);
        if (value == null) {
            return null;
        }
        try {
            if (value.matches("[0-9]+")) {
                return Integer.valueOf(value);
            }
        } catch (NumberFormatException ignored) {
            // The supplied value is outside the integer range.
        }
        throw invalid(field, "Expected a non-negative integer");
    }

    private static <E extends Enum<E>> E status(MultiValueMap<String, String> params,
                                               String field, Class<E> type) {
        String value = params.getFirst(field);
        try {
            return value == null ? null : Enum.valueOf(type, value);
        } catch (IllegalArgumentException ex) {
            throw invalid(field, "Unsupported status");
        }
    }
}
