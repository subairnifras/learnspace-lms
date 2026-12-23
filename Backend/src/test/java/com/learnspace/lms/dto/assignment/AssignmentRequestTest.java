package com.learnspace.lms.dto.assignment;

import jakarta.validation.Validation;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;

import static com.learnspace.lms.dto.common.PatchField.*;
import static org.junit.jupiter.api.Assertions.*;

class AssignmentRequestTest {
    private static final jakarta.validation.ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Instant DUE = Instant.parse("2030-01-01T00:00:00.123456Z");

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    private boolean valid(Object request) {
        return FACTORY.getValidator().validate(request).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "1", "99999.99", "0", "-1", "1.000", "100000", "1E+2"})
    void marksAreExactForBothOperations(String number) {
        var marks = new BigDecimal(number);
        boolean expected = java.util.Set.of("0.01", "1", "99999.99").contains(number);
        assertEquals(expected, valid(new CreateAssignmentRequest("Title", null, null, DUE, marks)));
        assertEquals(expected, valid(new UpdateAssignmentRequest(absent(), absent(), absent(), absent(), of(marks))));
    }

    @Test
    void stripsOnlyTitleAndRedactsLogs() {
        String title = "x".repeat(255);
        String text = "  secret\nline  ";
        var create = new CreateAssignmentRequest(" " + title + " ", text, text, DUE, BigDecimal.ONE);
        var patch = new UpdateAssignmentRequest(of(" " + title), of(text), of(text), absent(), absent());
        assertTrue(valid(create));
        assertTrue(valid(patch));
        assertEquals(title, create.title());
        assertEquals(title, patch.title().value());
        assertEquals(text, create.instructions());
        assertEquals(text, patch.description().value());
        assertFalse(create.toString().contains("secret"));
        assertFalse(patch.toString().contains("secret"));
    }

    @Test
    void rejectsMissingRequiredValuesAndExcessPrecision() {
        assertEquals(3, FACTORY.getValidator().validate(
                new CreateAssignmentRequest(null, null, null, null, null)).size());
        assertFalse(valid(new CreateAssignmentRequest("T", null, null, DUE.plusNanos(1), BigDecimal.ONE)));
        assertFalse(valid(new UpdateAssignmentRequest(absent(), absent(), absent(), of(DUE.plusNanos(1)), absent())));
        assertTrue(valid(new UpdateAssignmentRequest(absent(), absent(), absent(), of(DUE), absent())));
    }

    @Test
    void rejectsInvalidText() {
        for (String title : new String[]{"   ", "a".repeat(256), "a\0b"}) {
            assertFalse(valid(new CreateAssignmentRequest(title, null, null, DUE, BigDecimal.ONE)));
            assertFalse(valid(new UpdateAssignmentRequest(of(title), absent(), absent(), absent(), absent())));
        }
        assertFalse(valid(new CreateAssignmentRequest("T", "\0", null, DUE, BigDecimal.ONE)));
        assertFalse(valid(new UpdateAssignmentRequest(absent(), absent(), of("\0"), absent(), absent())));
    }

    @Test
    void patchRequiresPresenceAndOnlyBriefFieldsCanBeCleared() {
        assertFalse(valid(new UpdateAssignmentRequest(absent(), absent(), absent(), absent(), absent())));
        assertFalse(valid(new UpdateAssignmentRequest(of(null), absent(), absent(), absent(), absent())));
        assertFalse(valid(new UpdateAssignmentRequest(absent(), absent(), absent(), of(null), absent())));
        assertFalse(valid(new UpdateAssignmentRequest(absent(), absent(), absent(), absent(), of(null))));
        var patch = new UpdateAssignmentRequest(absent(), of(null), of(null), absent(), absent());
        assertTrue(valid(patch));
        assertTrue(patch.description().isExplicitNull());
        assertTrue(patch.instructions().isExplicitNull());
        assertTrue(patch.title().isAbsent());
        assertThrows(NullPointerException.class,
                () -> new UpdateAssignmentRequest(null, absent(), absent(), absent(), absent()));
    }
}
