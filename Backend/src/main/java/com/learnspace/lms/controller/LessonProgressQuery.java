package com.learnspace.lms.controller;

import com.learnspace.lms.service.LessonProgressQueryPolicy;
import com.learnspace.lms.service.LessonProgressQueryPolicy.Listing;
import org.springframework.util.MultiValueMap;

import java.util.Set;

import static com.learnspace.lms.controller.CourseHttpInput.*;

record LessonProgressQuery(Integer page, Integer size, String sortBy, String direction,
                           String state, String enrollmentStatus, Long studentId, Long courseId, Long instructorId) {

    private static final Set<String> LESSON_FIELDS = Set.of("page", "size", "state");
    private static final Set<String> SUMMARY_FIELDS =
            Set.of("page", "size", "sortBy", "sortDirection", "enrollmentStatus");
    private static final Set<String> ADMIN_IDS = Set.of("studentId", "courseId", "instructorId");

    static LessonProgressQuery parse(Listing listing, MultiValueMap<String, String> params) {
        var fields = listing == Listing.LESSONS ? LESSON_FIELDS : SUMMARY_FIELDS;
        params.forEach((field, values) -> {
            if (!fields.contains(field) && !(listing == Listing.ADMIN && ADMIN_IDS.contains(field))) {
                throw invalid("request", "Unsupported query parameter");
            }
            if (values.size() != 1 || values.getFirst() == null) {
                throw invalid(field, "Supply a single value");
            }
        });
        Integer page = number(params, "page");
        Integer size = number(params, "size");
        String sortBy = params.getFirst("sortBy");
        String direction = params.getFirst("sortDirection");
        String state = params.getFirst("state");
        String status = params.getFirst("enrollmentStatus");
        LessonProgressQueryPolicy.pageRequest(listing, page, size, sortBy, direction);
        LessonProgressQueryPolicy.state(state);
        LessonProgressQueryPolicy.enrollmentStatus(status);
        return new LessonProgressQuery(page, size, sortBy, direction, state, status,
                filter(params, "studentId"), filter(params, "courseId"), filter(params, "instructorId"));
    }

    private static Long filter(MultiValueMap<String, String> params, String field) {
        String value = params.getFirst(field);
        return value == null ? null : id(field, value);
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
            // Report overflow with the same public validation error as malformed input.
        }
        throw invalid(field, "Expected a non-negative integer");
    }
}
