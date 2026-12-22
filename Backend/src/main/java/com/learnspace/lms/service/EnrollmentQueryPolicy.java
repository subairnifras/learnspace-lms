package com.learnspace.lms.service;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.exception.RequestValidationException;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

/** Shared by history, roster and administrative queries. Null means omitted. */
public final class EnrollmentQueryPolicy {

    private EnrollmentQueryPolicy() {
    }

    public static PageRequest pageRequest(Integer page, Integer size, String sortBy, String sortDirection) {
        int number = page == null ? 0 : page;
        int limit = size == null ? 20 : size;
        if (number < 0) {
            throw invalid("page", "Page must be non-negative");
        }
        if (limit < 1 || limit > 100) {
            throw invalid("size", "Size must be between 1 and 100");
        }
        if ((long) number * limit > Integer.MAX_VALUE) {
            throw invalid("page", "Page offset must not exceed 2147483647");
        }

        String field = sortBy == null ? "enrolledAt" : sortBy;
        String property = switch (field) {
            case "id", "enrolledAt", "completedAt", "status" -> field;
            case "courseCode" -> "course.courseCode";
            case "courseTitle" -> "course.title";
            default -> throw invalid("sortBy", "Unsupported enrollment sort field");
        };
        Sort.Direction direction = switch (sortDirection == null ? "desc" : sortDirection) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw invalid("sortDirection", "Expected asc or desc");
        };
        Sort.Order primary = new Sort.Order(direction, property);
        Sort sort = Sort.by(property.equals("completedAt") ? primary.nullsLast() : primary);
        if (!property.equals("id")) {
            sort = sort.and(Sort.by(direction, "id"));
        }
        return PageRequest.of(number, limit, sort);
    }

    public static EnrollmentStatus status(String value) {
        if (value == null) {
            return null;
        }
        try {
            return EnrollmentStatus.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw invalid("status", "Expected ACTIVE, COMPLETED or CANCELLED");
        }
    }

    public static String search(String value) {
        if (value == null) {
            return null;
        }
        if (value.indexOf('\0') >= 0) {
            throw invalid("search", "Search cannot contain a null character");
        }
        String term = value.strip();
        return term.isEmpty() ? null : term;
    }

    private static RequestValidationException invalid(String field, String message) {
        return new RequestValidationException(List.of(new FieldValidationError(field, message)));
    }
}
