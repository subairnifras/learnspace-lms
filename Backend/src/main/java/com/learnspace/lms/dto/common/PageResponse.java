package com.learnspace.lms.dto.common;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Objects;

/**
 * Generic paginated API response.
 *
 * Provides pagination metadata according to the
 * approved course management API contract without
 * exposing Spring Data Page implementation details.
 *
 * @param <T> response content type
 */
public record PageResponse<T>(

        List<T> content,

        int page,

        int size,

        long totalElements,

        int totalPages,

        boolean first,

        boolean last

) {

    public PageResponse {

        Objects.requireNonNull(
                content,
                "Page content is required."
        );

        content = List.copyOf(content);

        if (page < 0) {

            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }

        if (size < 0) {

            throw new IllegalArgumentException(
                    "Page size cannot be negative."
            );
        }

        if (totalElements < 0) {

            throw new IllegalArgumentException(
                    "Total elements cannot be negative."
            );
        }

        if (totalPages < 0) {

            throw new IllegalArgumentException(
                    "Total pages cannot be negative."
            );
        }

        if (content.size() > size) {

            throw new IllegalArgumentException(
                    "Page content cannot exceed the configured page size."
            );
        }
    }

    /**
     * Creates an API pagination response
     * from a Spring Data Page object.
     *
     * @param page Spring Data page
     * @param <T> response content type
     * @return API pagination response
     */
    public static <T> PageResponse<T> from(Page<T> page) {

        Objects.requireNonNull(
                page,
                "Page object is required."
        );

        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}