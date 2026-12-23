package com.learnspace.lms.service;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.enums.AssignmentStatus;
import com.learnspace.lms.exception.RequestValidationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.util.MultiValueMap;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class AssignmentQueryPolicy {
    private AssignmentQueryPolicy() {}

    public enum Listing { COURSE, MY, UPCOMING, ADMIN }

    public record Query(PageRequest page, Long courseId, Long instructorId, String status,
                        String search, Instant dueFrom, Instant dueTo) {}

    private static final Set<String> COMMON = Set.of("page", "size", "sortBy", "sortDirection",
            "search", "dueFrom", "dueTo");
    private static final Set<String> SORTS = Set.of("id", "title", "dueAt", "maxMarks", "createdAt", "updatedAt");
    private static final Pattern UTC = Pattern.compile(
            "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}([.][0-9]{1,6})?Z");

    /** Validate before flattening parameters so duplicate keys cannot silently override filters. */
    public static Query parse(Listing listing, MultiValueMap<String, String> params) {
        Objects.requireNonNull(listing);
        params.forEach((key, values) -> {
            if (!allowed(listing, key)) {
                throw invalid("query", "Unsupported assignment parameter");
            }
            if (values == null || values.size() != 1 || values.getFirst() == null) {
                throw invalid(key, "Supply exactly one value");
            }
        });
        String status = params.getFirst("status");
        if (status != null) {
            try {
                if (AssignmentStatus.valueOf(status) == AssignmentStatus.DRAFT && listing == Listing.MY) {
                    throw invalid("status", "Expected OPEN or CLOSED");
                }
            } catch (IllegalArgumentException ex) {
                throw invalid("status", "Unsupported assignment status");
            }
        }
        String search = params.getFirst("search");
        if (search != null) {
            if (search.indexOf('\0') >= 0) {
                throw invalid("search", "Search must not contain null characters");
            }
            search = search.isBlank() ? null : search.strip();
        }
        Instant from = instant("dueFrom", params.getFirst("dueFrom"));
        Instant to = instant("dueTo", params.getFirst("dueTo"));
        if (from != null && to != null && !from.isBefore(to)) {
            throw invalid("dueTo", "Upper bound must be later than dueFrom");
        }
        return new Query(pageRequest(params), optionalId(params, "courseId"), optionalId(params, "instructorId"),
                status, search, from, to);
    }

    private static boolean allowed(Listing listing, String key) {
        return switch (key) {
            case "status" -> listing != Listing.UPCOMING;
            case "courseId" -> listing != Listing.COURSE;
            case "instructorId" -> listing == Listing.ADMIN;
            default -> COMMON.contains(key);
        };
    }

    private static PageRequest pageRequest(MultiValueMap<String, String> params) {
        long page = params.containsKey("page") ? unsigned("page", params.getFirst("page")) : 0;
        long size = params.containsKey("size") ? unsigned("size", params.getFirst("size")) : 20;
        if (size < 1 || size > 100) {
            throw invalid("size", "Size must be between 1 and 100");
        }
        if (page > Integer.MAX_VALUE / size) {
            throw invalid("page", "Page offset must not exceed 2147483647");
        }
        String field = params.containsKey("sortBy") ? params.getFirst("sortBy") : "dueAt";
        if (!SORTS.contains(field)) {
            throw invalid("sortBy", "Unsupported assignment sort field");
        }
        Sort.Direction direction = switch (params.getFirst("sortDirection")) {
            case null -> Sort.Direction.ASC;
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw invalid("sortDirection", "Expected asc or desc");
        };
        Sort sort = field.equals("id") ? Sort.by(direction, field) : Sort.by(direction, field, "id");
        return PageRequest.of((int) page, (int) size, sort);
    }

    private static Long optionalId(MultiValueMap<String, String> params, String field) {
        return params.containsKey(field) ? positiveId(field, params.getFirst(field)) : null;
    }

    public static long positiveId(String field, String value) {
        long id = unsigned(field, value);
        if (id == 0) {
            throw invalid(field, "Expected a positive identifier");
        }
        return id;
    }

    private static long unsigned(String field, String value) {
        if (value != null && value.matches("[0-9]+")) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException ignored) {
                // Overflow uses the same safe validation error as malformed input.
            }
        }
        throw invalid(field, "Expected an unsigned decimal integer in range");
    }

    public static Instant instant(String field, String value) {
        if (value == null) {
            return null;
        }
        if (UTC.matcher(value).matches()) {
            try {
                return LocalDateTime.parse(value.substring(0, value.length() - 1)).toInstant(ZoneOffset.UTC);
            } catch (DateTimeException ignored) {
                // Reject invalid dates, leap seconds and 24:00 without normalization.
            }
        }
        throw invalid(field, "Expected a UTC timestamp ending in Z with at most six fractional digits");
    }

    private static RequestValidationException invalid(String field, String message) {
        return new RequestValidationException(List.of(new FieldValidationError(field, message)));
    }
}
