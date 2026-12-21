 package com.learnspace.lms.dto.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PatchFieldTest {

    @Test
    void shouldCreateAbsentField() {

        PatchField<String> field = PatchField.absent();

        assertFalse(field.present());
        assertNull(field.value());
        assertTrue(field.isAbsent());
        assertFalse(field.isExplicitNull());
        assertFalse(field.hasValue());
    }

    @Test
    void shouldCreateExplicitNullField() {

        PatchField<String> field = PatchField.of(null);

        assertTrue(field.present());
        assertNull(field.value());
        assertFalse(field.isAbsent());
        assertTrue(field.isExplicitNull());
        assertFalse(field.hasValue());
    }

    @Test
    void shouldCreatePresentStringField() {

        PatchField<String> field =
                PatchField.of("Updated course title");

        assertTrue(field.present());
        assertEquals("Updated course title", field.value());
        assertFalse(field.isAbsent());
        assertFalse(field.isExplicitNull());
        assertTrue(field.hasValue());
    }

    @Test
    void shouldCreatePresentIntegerField() {

        PatchField<Integer> field = PatchField.of(10);

        assertTrue(field.present());
        assertEquals(10, field.value());
        assertTrue(field.hasValue());
    }

    @Test
    void shouldCreatePresentBooleanField() {

        PatchField<Boolean> field = PatchField.of(false);

        assertTrue(field.present());
        assertEquals(Boolean.FALSE, field.value());
        assertTrue(field.hasValue());
    }

    @Test
    void shouldRejectAbsentFieldContainingValue() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PatchField<>(false, "Invalid value")
        );
    }

    @Test
    void shouldAllowAbsentFieldContainingNull() {

        PatchField<String> field =
                new PatchField<>(false, null);

        assertTrue(field.isAbsent());
        assertNull(field.value());
    }

    @Test
    void shouldDistinguishAbsentFromExplicitNull() {

        PatchField<String> absent = PatchField.absent();
        PatchField<String> explicitNull = PatchField.of(null);

        assertNotEquals(absent, explicitNull);

        assertTrue(absent.isAbsent());
        assertTrue(explicitNull.isExplicitNull());
    }

    @Test
    void shouldSupportRecordEquality() {

        PatchField<String> first = PatchField.of("Java");
        PatchField<String> second = PatchField.of("Java");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldDistinguishDifferentValues() {

        PatchField<String> first = PatchField.of("Java");
        PatchField<String> second = PatchField.of("Python");

        assertNotEquals(first, second);
    }

    @Test
    void shouldPreserveEmptyStringAsPresentValue() {

        PatchField<String> field = PatchField.of("");

        assertTrue(field.present());
        assertTrue(field.hasValue());
        assertFalse(field.isExplicitNull());
        assertEquals("", field.value());
    }

    @Test
    void shouldPreserveZeroAsPresentValue() {

        PatchField<Integer> field = PatchField.of(0);

        assertTrue(field.present());
        assertTrue(field.hasValue());
        assertEquals(0, field.value());
    }

    @Test
    void shouldRedactValueFromToString() {

        String sensitiveValue = "sensitive-test-value";

        PatchField<String> field =
                PatchField.of(sensitiveValue);

        String result = field.toString();

        assertFalse(result.contains(sensitiveValue));
        assertTrue(result.contains("present=true"));
        assertTrue(result.contains("<redacted>"));
    }

    @Test
    void shouldRedactAbsentFieldToString() {

        PatchField<String> field = PatchField.absent();

        assertEquals(
                "PatchField[present=false, value=<redacted>]",
                field.toString()
        );
    }

    @Test
    void shouldRedactExplicitNullFieldToString() {

        PatchField<String> field = PatchField.of(null);

        assertEquals(
                "PatchField[present=true, value=<redacted>]",
                field.toString()
        );
    }
}