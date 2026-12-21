package com.learnspace.lms.service;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.exception.RequestValidationException;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

/** Null parameters indicate omitted query options. */
public final class CourseQueryPolicy {

    private static final Set<String> SORT_FIELDS =
            Set.of("id", "courseCode", "title", "createdAt", "updatedAt");

    private CourseQueryPolicy() {
    }

    public static PageRequest courses(
            Integer page, Integer size, String sortBy, String sortDirection
    ) {
        return pageRequest(page, size, sortBy, sortDirection, "");
    }

    public static PageRequest enrolled(
            Integer page, Integer size, String sortBy, String sortDirection
    ) {
        return pageRequest(page, size, sortBy, sortDirection, "course.");
    }

    public static Set<EnrollmentStatus> enrollmentStatuses(EnrollmentStatus filter) {
        if (filter == null) {
            return CourseAccessService.ELIGIBLE_ENROLLMENTS;
        }
        if (!CourseAccessService.ELIGIBLE_ENROLLMENTS.contains(filter)) {
            throw invalid("enrollmentStatus", "Expected ACTIVE or COMPLETED");
        }
        return Set.of(filter);
    }

    private static PageRequest pageRequest(
            Integer page, Integer size, String sortBy, String sortDirection, String prefix
    ) {
        int number = page == null ? 0 : page;
        int limit = size == null ? 20 : size;
        if (number < 0) {
            throw invalid("page", "Page must be non-negative");
        }
        if (limit < 1 || limit > 100) {
            throw invalid("size", "Size must be between 1 and 100");
        }
        // JPA setFirstResult accepts a signed 32-bit offset.
        if ((long) number * limit > Integer.MAX_VALUE) {
            throw invalid("page", "Page offset must not exceed 2147483647");
        }

        String field = sortBy == null ? "createdAt" : sortBy;
        if (!SORT_FIELDS.contains(field)) {
            throw invalid("sortBy", "Unsupported course sort field");
        }
        Sort.Direction direction = switch (sortDirection == null ? "desc" : sortDirection) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw invalid("sortDirection", "Expected asc or desc");
        };

        Sort sort = Sort.by(direction, prefix + field);
        if (!field.equals("id")) {
            sort = sort.and(Sort.by(direction, prefix + "id"));
        }
        return PageRequest.of(number, limit, sort);
    }

    private static RequestValidationException invalid(String field, String message) {
        return new RequestValidationException(List.of(new FieldValidationError(field, message)));
    }
}
