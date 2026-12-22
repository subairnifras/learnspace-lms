package com.learnspace.lms.controller;

import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.service.EnrollmentQueryPolicy;
import org.springframework.util.MultiValueMap;

import java.util.Set;

import static com.learnspace.lms.controller.CourseHttpInput.*;

record EnrollmentListQuery(EnrollmentStatus status, String search, Long studentId, Long courseId,
                           Long instructorId, Integer page, Integer size, String sortBy, String direction) {

    private static final Set<String> COMMON = Set.of("page", "size", "sortBy", "sortDirection", "status");

    static EnrollmentListQuery parse(MultiValueMap<String, String> params, String... filters) {
        Set<String> allowed = Set.of(filters);
        params.forEach((field, values) -> {
            if (!COMMON.contains(field) && !allowed.contains(field)) {
                throw invalid("request", "Unsupported query parameter");
            }
            if (values.size() != 1 || values.getFirst() == null) {
                throw invalid(field, "Supply a single value");
            }
        });
        Integer page = number(params.getFirst("page"), "page");
        Integer size = number(params.getFirst("size"), "size");
        String sort = params.getFirst("sortBy");
        String direction = params.getFirst("sortDirection");
        EnrollmentQueryPolicy.pageRequest(page, size, sort, direction);
        return new EnrollmentListQuery(EnrollmentQueryPolicy.status(params.getFirst("status")),
                EnrollmentQueryPolicy.search(params.getFirst("search")), filter(params, "studentId"),
                filter(params, "courseId"), filter(params, "instructorId"), page, size, sort, direction);
    }

    private static Long filter(MultiValueMap<String, String> params, String key) {
        String value = params.getFirst(key);
        return value == null ? null : id(key, value);
    }

    private static Integer number(String value, String field) {
        if (value == null) {
            return null;
        }
        try {
            if (value.matches("[0-9]+")) {
                return Integer.valueOf(value);
            }
        } catch (NumberFormatException ignored) {
            // Overflow and malformed input use the same public validation error.
        }
        throw invalid(field, "Expected a non-negative integer");
    }
}
