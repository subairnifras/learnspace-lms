package com.learnspace.lms.dto.course;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InstructorSummaryResponseTest {

    @Test
    void shouldCreateValidInstructorSummary() {

        InstructorSummaryResponse response =
                new InstructorSummaryResponse(
                        1L,
                        "John",
                        "Smith"
                );

        assertEquals(1L, response.id());
        assertEquals("John", response.firstName());
        assertEquals("Smith", response.lastName());
    }

    @Test
    void shouldRejectNullId() {

        assertThrows(
                NullPointerException.class,
                () -> new InstructorSummaryResponse(
                        null,
                        "John",
                        "Smith"
                )
        );
    }

    @Test
    void shouldRejectNullFirstName() {

        assertThrows(
                NullPointerException.class,
                () -> new InstructorSummaryResponse(
                        1L,
                        null,
                        "Smith"
                )
        );
    }

    @Test
    void shouldRejectNullLastName() {

        assertThrows(
                NullPointerException.class,
                () -> new InstructorSummaryResponse(
                        1L,
                        "John",
                        null
                )
        );
    }

    @Test
    void shouldRejectZeroId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new InstructorSummaryResponse(
                        0L,
                        "John",
                        "Smith"
                )
        );
    }

    @Test
    void shouldRejectNegativeId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new InstructorSummaryResponse(
                        -1L,
                        "John",
                        "Smith"
                )
        );
    }

    @Test
    void shouldRejectBlankFirstName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new InstructorSummaryResponse(
                        1L,
                        " ",
                        "Smith"
                )
        );
    }

    @Test
    void shouldRejectBlankLastName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new InstructorSummaryResponse(
                        1L,
                        "John",
                        " "
                )
        );
    }

    @Test
    void shouldRedactPersonalInformationInToString() {

        InstructorSummaryResponse response =
                new InstructorSummaryResponse(
                        1L,
                        "John",
                        "Smith"
                );

        assertEquals(
                "InstructorSummaryResponse[redacted]",
                response.toString()
        );

        assertFalse(response.toString().contains("John"));
        assertFalse(response.toString().contains("Smith"));
    }
}