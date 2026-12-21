package com.learnspace.lms.dto.module;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ModuleResponseTest {

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-01T10:00:00Z");

    private static final Instant UPDATED_AT =
            Instant.parse("2026-12-02T10:00:00Z");

    @Test
    void shouldCreateValidModuleResponse() {

        ModuleResponse response = new ModuleResponse(
                10L,
                20L,
                "Introduction to Java",
                "Module description",
                1,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals(10L, response.id());
        assertEquals(20L, response.courseId());
        assertEquals("Introduction to Java", response.title());
        assertEquals("Module description", response.description());
        assertEquals(1, response.sortOrder());
        assertEquals(CREATED_AT, response.createdAt());
        assertEquals(UPDATED_AT, response.updatedAt());
    }

    @Test
    void shouldAcceptNullDescription() {

        ModuleResponse response = new ModuleResponse(
                10L,
                20L,
                "Introduction to Java",
                null,
                1,
                CREATED_AT,
                UPDATED_AT
        );

        assertNull(response.description());
    }

    @Test
    void shouldAcceptEmptyDescription() {

        ModuleResponse response = new ModuleResponse(
                10L,
                20L,
                "Introduction to Java",
                "",
                1,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals("", response.description());
    }

    @Test
    void shouldRejectNullModuleId() {

        assertThrows(
                NullPointerException.class,
                () -> new ModuleResponse(
                        null,
                        20L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroModuleId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        0L,
                        20L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeModuleId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        -1L,
                        20L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullCourseId() {

        assertThrows(
                NullPointerException.class,
                () -> new ModuleResponse(
                        10L,
                        null,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroCourseId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        0L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeCourseId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        -1L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                NullPointerException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        null,
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "   ",
                        null,
                        1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectZeroSortOrder() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "Introduction to Java",
                        null,
                        0,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNegativeSortOrder() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "Introduction to Java",
                        null,
                        -1,
                        CREATED_AT,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldAcceptPositiveSortOrder() {

        ModuleResponse response = createResponse(5);

        assertEquals(5, response.sortOrder());
    }

    @Test
    void shouldAcceptMaximumSortOrder() {

        ModuleResponse response =
                createResponse(Integer.MAX_VALUE);

        assertEquals(Integer.MAX_VALUE, response.sortOrder());
    }

    @Test
    void shouldRejectNullCreatedAt() {

        assertThrows(
                NullPointerException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "Introduction to Java",
                        null,
                        1,
                        null,
                        UPDATED_AT
                )
        );
    }

    @Test
    void shouldRejectNullUpdatedAt() {

        assertThrows(
                NullPointerException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        null
                )
        );
    }

    @Test
    void shouldRejectUpdatedAtBeforeCreatedAt() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ModuleResponse(
                        10L,
                        20L,
                        "Introduction to Java",
                        null,
                        1,
                        CREATED_AT,
                        CREATED_AT.minusSeconds(1)
                )
        );
    }

    @Test
    void shouldAcceptEqualTimestamps() {

        ModuleResponse response = new ModuleResponse(
                10L,
                20L,
                "Introduction to Java",
                null,
                1,
                CREATED_AT,
                CREATED_AT
        );

        assertEquals(response.createdAt(), response.updatedAt());
    }

    @Test
    void shouldPreserveDescriptionFormatting() {

        String description = "  First line\nSecond line  ";

        ModuleResponse response = new ModuleResponse(
                10L,
                20L,
                "Introduction to Java",
                description,
                1,
                CREATED_AT,
                UPDATED_AT
        );

        assertEquals(description, response.description());
    }

    @Test
    void shouldSupportRecordEquality() {

        ModuleResponse first = createResponse(1);

        ModuleResponse second = createResponse(1);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldDistinguishDifferentSortOrders() {

        ModuleResponse first = createResponse(1);

        ModuleResponse second = createResponse(2);

        assertNotEquals(first, second);
    }

    @Test
    void shouldDistinguishDifferentCourseIds() {

        ModuleResponse first = createResponse(1);

        ModuleResponse second = new ModuleResponse(
                10L,
                30L,
                "Introduction to Java",
                "Module description",
                1,
                CREATED_AT,
                UPDATED_AT
        );

        assertNotEquals(first, second);
    }

    private ModuleResponse createResponse(int sortOrder) {

        return new ModuleResponse(
                10L,
                20L,
                "Introduction to Java",
                "Module description",
                sortOrder,
                CREATED_AT,
                UPDATED_AT
        );
    }
}