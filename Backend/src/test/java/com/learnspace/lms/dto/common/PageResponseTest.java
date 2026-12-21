package com.learnspace.lms.dto.common;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PageResponseTest {

    @Test
    void shouldCreateValidPageResponse() {

        PageResponse<String> response = new PageResponse<>(
                List.of("Course One", "Course Two"),
                0,
                10,
                2,
                1,
                true,
                true
        );

        assertEquals(2, response.content().size());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(2L, response.totalElements());
        assertEquals(1, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void shouldRejectNullContent() {

        assertThrows(
                NullPointerException.class,
                () -> new PageResponse<>(
                        null,
                        0, 10, 0, 0,
                        true, true
                )
        );
    }

    @Test
    void shouldRejectNegativePageNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PageResponse<>(
                        List.of(),
                        -1, 10, 0, 0,
                        true, true
                )
        );
    }

    @Test
    void shouldRejectNegativePageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PageResponse<>(
                        List.of(),
                        0, -1, 0, 0,
                        true, true
                )
        );
    }

    @Test
    void shouldRejectNegativeTotalElements() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PageResponse<>(
                        List.of(),
                        0, 10, -1, 0,
                        true, true
                )
        );
    }

    @Test
    void shouldRejectNegativeTotalPages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PageResponse<>(
                        List.of(),
                        0, 10, 0, -1,
                        true, true
                )
        );
    }

    @Test
    void shouldRejectContentExceedingPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PageResponse<>(
                        List.of("A", "B"),
                        0, 1, 2, 2,
                        true, false
                )
        );
    }

    @Test
    void shouldContainOnlyApprovedRecordComponents() {

        String[] expectedComponents = {
                "content",
                "page",
                "size",
                "totalElements",
                "totalPages",
                "first",
                "last"
        };

        String[] actualComponents =
                Arrays.stream(
                                PageResponse.class
                                        .getRecordComponents()
                        )
                        .map(component -> component.getName())
                        .toArray(String[]::new);

        assertArrayEquals(
                expectedComponents,
                actualComponents
        );
    }

    @Test
    void shouldAcceptEmptyPage() {

        PageResponse<String> response = new PageResponse<>(
                List.of(),
                0,
                20,
                0,
                0,
                true,
                true
        );

        assertTrue(response.content().isEmpty());
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertEquals(0L, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void shouldCreateResponseFromSpringDataPage() {

        PageImpl<String> page = new PageImpl<>(
                List.of("Course One", "Course Two"),
                PageRequest.of(0, 10),
                2
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertEquals(2, response.content().size());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(2L, response.totalElements());
        assertEquals(1, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void shouldRejectNullSpringDataPage() {

        assertThrows(
                NullPointerException.class,
                () -> PageResponse.from(null)
        );
    }

    @Test
    void shouldReturnImmutableContent() {

        PageResponse<String> response = new PageResponse<>(
                List.of("Course One"),
                0, 10, 1, 1,
                true, true
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.content().add("Course Two")
        );
    }

    @Test
    void shouldPreserveSecondPageMetadata() {

        PageImpl<String> page = new PageImpl<>(
                List.of("Course Three", "Course Four"),
                PageRequest.of(1, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertEquals(1, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertFalse(response.first());
        assertFalse(response.last());
    }

    @Test
    void shouldIdentifyLastPage() {

        PageImpl<String> page = new PageImpl<>(
                List.of("Course Five"),
                PageRequest.of(2, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertEquals(2, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertTrue(response.last());
        assertFalse(response.first());
    }

    @Test
    void shouldHandleEmptySpringDataPage() {

        PageImpl<String> page = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 20),
                0
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertTrue(response.content().isEmpty());
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertEquals(0L, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void shouldDefensivelyCopyMutableContent() {

        List<String> originalContent =
                new ArrayList<>(List.of("Course One"));

        PageResponse<String> response = new PageResponse<>(
                originalContent,
                0, 10, 1, 1,
                true, true
        );

        originalContent.add("Course Two");

        assertEquals(
                List.of("Course One"),
                response.content()
        );
    }

    @Test
    void shouldRejectNullContentElements() {

        List<String> content = new ArrayList<>();

        content.add("Course One");
        content.add(null);

        assertThrows(
                NullPointerException.class,
                () -> new PageResponse<>(
                        content,
                        0, 10, 2, 1,
                        true, true
                )
        );
    }

    @Test
    void shouldHandlePageBeyondAvailableResults() {

        PageImpl<String> page = new PageImpl<>(
                List.of(),
                PageRequest.of(5, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertTrue(response.content().isEmpty());
        assertEquals(5, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertFalse(response.first());
        assertTrue(response.last());
    }

    @Test
    void shouldSupportRecordEquality() {

        PageResponse<String> first = new PageResponse<>(
                List.of("Course One"),
                0, 10, 1, 1,
                true, true
        );

        PageResponse<String> second = new PageResponse<>(
                List.of("Course One"),
                0, 10, 1, 1,
                true, true
        );

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldPreserveLongTotalElements() {

        long totalElements = 3_000_000_000L;

        PageResponse<String> response = new PageResponse<>(
                List.of("Course One"),
                0,
                20,
                totalElements,
                150_000_000,
                true,
                false
        );

        assertEquals(
                totalElements,
                response.totalElements()
        );
    }
}