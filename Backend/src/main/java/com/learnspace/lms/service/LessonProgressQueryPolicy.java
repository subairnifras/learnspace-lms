package com.learnspace.lms.service;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.dto.progress.LessonProgressResponse.State;
import com.learnspace.lms.enums.EnrollmentStatus;
import com.learnspace.lms.exception.RequestValidationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

/** Null options are omitted. Sort names correspond to aliases in ProgressQueries. */
public final class LessonProgressQueryPolicy {

    private LessonProgressQueryPolicy() {}

    public enum Listing {
        LESSONS(null, null, Set.of()),
        MY("lastAccessedAt", Sort.Direction.DESC,
                Set.of("courseCode", "courseTitle", "lastAccessedAt", "progressPercent")),
        STUDENTS("studentId", Sort.Direction.ASC,
                Set.of("studentId", "lastAccessedAt", "progressPercent")),
        ADMIN("lastAccessedAt", Sort.Direction.DESC,
                Set.of("studentId", "courseCode", "courseTitle", "lastAccessedAt", "progressPercent"));

        private final String defaultField;
        private final Sort.Direction defaultDirection;
        private final Set<String> fields;

        Listing(String defaultField, Sort.Direction defaultDirection, Set<String> fields) {
            this.defaultField = defaultField;
            this.defaultDirection = defaultDirection;
            this.fields = fields;
        }

        private Sort sort(String sortBy, String direction) {
            if (sortBy != null && !fields.contains(sortBy)) {
                throw invalid("sortBy", "Unsupported progress sort field");
            }
            if (this == LESSONS) {
                if (direction != null) {
                    throw invalid("sortDirection", "Lesson order is fixed");
                }
                // The repository orders by module, lesson and lesson ID.
                return Sort.unsorted();
            }
            String field = sortBy == null ? defaultField : sortBy;
            Sort.Direction order = direction == null ? defaultDirection : switch (direction) {
                case "asc" -> Sort.Direction.ASC;
                case "desc" -> Sort.Direction.DESC;
                default -> throw invalid("sortDirection", "Expected asc or desc");
            };
            var primary = new Sort.Order(order, field);
            if (field.equals("lastAccessedAt")) {
                primary = primary.nullsLast();
            }
            return Sort.by(primary, new Sort.Order(order, "enrollmentId"));
        }
    }

    public static PageRequest pageRequest(Listing listing, Integer page, Integer size,
                                          String sortBy, String direction) {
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
        return PageRequest.of(number, limit, listing.sort(sortBy, direction));
    }

    public static State state(String value) {
        if (value == null) {
            return null;
        }
        try {
            return State.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw invalid("state", "Expected NOT_STARTED, IN_PROGRESS or COMPLETED");
        }
    }

    public static EnrollmentStatus enrollmentStatus(String value) {
        if (value == null) {
            return null;
        }
        return switch (value) {
            case "ACTIVE" -> EnrollmentStatus.ACTIVE;
            case "COMPLETED" -> EnrollmentStatus.COMPLETED;
            default -> throw invalid("enrollmentStatus", "Expected ACTIVE or COMPLETED");
        };
    }

    private static RequestValidationException invalid(String field, String message) {
        return new RequestValidationException(List.of(new FieldValidationError(field, message)));
    }
}
