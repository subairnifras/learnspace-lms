package com.learnspace.lms.dto.module;

import com.learnspace.lms.dto.common.PatchField;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpdateModuleRequestTest {

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    @BeforeAll
    static void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    private void assertValid(UpdateModuleRequest request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(
            UpdateModuleRequest request,
            String field
    ) {

        assertTrue(
                validator.validate(request)
                        .stream()
                        .anyMatch(violation ->
                                violation.getPropertyPath()
                                        .toString()
                                        .equals(field)
                        ),
                "Expected validation failure for: " + field
        );
    }

    private UpdateModuleRequest withTitle(String value) {

        return new UpdateModuleRequest(
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateModuleRequest withDescription(
            String value
    ) {

        return new UpdateModuleRequest(
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent()
        );
    }

    private UpdateModuleRequest withSortOrder(
            Integer value
    ) {

        return new UpdateModuleRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value)
        );
    }

    // 01
    @Test
    void shouldAcceptAllValidFields() {

        assertValid(new UpdateModuleRequest(
                PatchField.of("Updated Module"),
                PatchField.of("Updated description"),
                PatchField.of(2)
        ));
    }

    // 02
    @Test
    void shouldRejectEmptyPatch() {

        assertInvalid(
                new UpdateModuleRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                ),
                "updatePresent"
        );
    }

    // 03
    @Test
    void shouldAcceptTitleOnly() {

        assertValid(withTitle("Updated Module"));
    }

    // 04
    @Test
    void shouldAcceptDescriptionOnly() {

        assertValid(withDescription(
                "Updated description"
        ));
    }

    // 05
    @Test
    void shouldAcceptSortOrderOnly() {

        assertValid(withSortOrder(2));
    }

    // 06
    @Test
    void shouldPreserveOmittedFields() {

        UpdateModuleRequest request =
                withTitle("Updated Module");

        assertTrue(request.title().present());
        assertTrue(request.description().isAbsent());
        assertTrue(request.sortOrder().isAbsent());

        assertEquals(
                "Updated Module",
                request.title().value()
        );

        assertValid(request);
    }

    // 07
    @Test
    void shouldNormalizeTitle() {

        UpdateModuleRequest request =
                withTitle("  Updated Module  ");

        assertEquals(
                "Updated Module",
                request.title().value()
        );

        assertValid(request);
    }

    // 08
    @Test
    void shouldPreserveDescriptionContent() {

        String description =
                "  Updated module description\n";

        UpdateModuleRequest request =
                withDescription(description);

        assertEquals(
                description,
                request.description().value()
        );

        assertValid(request);
    }

    // 09
    @Test
    void shouldPreserveSortOrder() {

        UpdateModuleRequest request =
                withSortOrder(15);

        assertEquals(
                Integer.valueOf(15),
                request.sortOrder().value()
        );

        assertValid(request);
    }

    // 10
    @Test
    void shouldRejectExplicitNullTitle() {

        assertInvalid(
                withTitle(null),
                "titleValid"
        );
    }

    // 11
    @Test
    void shouldRejectEmptyTitle() {

        assertInvalid(
                withTitle(""),
                "titleValid"
        );
    }

    // 12
    @Test
    void shouldRejectBlankTitle() {

        assertInvalid(
                withTitle("   "),
                "titleValid"
        );
    }

    // 13
    @Test
    void shouldAcceptMaximumLengthTitle() {

        assertValid(withTitle(
                "A".repeat(255)
        ));
    }

    // 14
    @Test
    void shouldRejectTitleExceedingMaximumLength() {

        assertInvalid(
                withTitle("A".repeat(256)),
                "titleValid"
        );
    }

    // 15
    @Test
    void shouldAcceptUnicodeTitle() {

        assertValid(withTitle(
                "Java Programming \u2013 Introduction"
        ));
    }

    // 16
    @Test
    void shouldAcceptExplicitNullDescription() {

        UpdateModuleRequest request =
                withDescription(null);

        assertTrue(
                request.description().isExplicitNull()
        );

        assertValid(request);
    }

    // 17
    @Test
    void shouldAcceptEmptyDescription() {

        assertValid(withDescription(""));
    }

    // 18
    @Test
    void shouldAcceptBlankDescription() {

        assertValid(withDescription("   "));
    }

    // 19
    @Test
    void shouldAcceptMaximumLengthDescription() {

        assertValid(withDescription(
                "A".repeat(10000)
        ));
    }

    // 20
    @Test
    void shouldRejectDescr9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8() {

        assertInvalid(
                withDescription("A".repeat(10001)),
                "descriptionValid"
        );
    }

    // 21
    @Test
    void shouldRejectExplicitNullSortOrder() {

        assertInvalid(
                withSortOrder(null),
                "sortOrderValid"
        );
    }

    // 22
    @Test
    void shouldRejectZeroSortOrder() {

        assertInvalid(
                withSortOrder(0),
                "sortOrderValid"
        );
    }

    // 23
    @Test
    void shouldRejectNegativeSortOrder() {

        assertInvalid(
                withSortOrder(-1),
                "sortOrderValid"
        );
    }

    // 24
    @Test
    void shouldRejectMinimumIntegerSortOrder() {

        assertInvalid(
                withSortOrder(Integer.MIN_VALUE),
                "sortOrderValid"
        );
    }

    // 25
    @Test
    void shouldAcceptMinimumPositiveSortOrder() {

        assertValid(withSortOrder(1));
    }

    // 26
    @Test
    void shouldAcceptPositiveSortOrder() {

        assertValid(withSortOrder(25));
    }

    // 27
    @Test
    void shouldAcceptMaximumIntegerSortOrder() {

        assertValid(withSortOrder(
                Integer.MAX_VALUE
        ));
    }

    // 28
    @Test
    void shouldAcceptTitleAndSortOrderUpdate() {

        UpdateModuleRequest request =
                new UpdateModuleRequest(
                        PatchField.of("Updated Module"),
                        PatchField.absent(),
                        PatchField.of(3)
                );

        assertTrue(
                request.description().isAbsent()
        );

        assertValid(request);
    }

    // 29
    @Test
    void shouldAcceptDescriptionClearWithTitleUpdate() {

        UpdateModuleRequest request =
                new UpdateModuleRequest(
                        PatchField.of("Updated Module"),
                        PatchField.of(null),
                        PatchField.absent()
                );

        assertTrue(
                request.description().isExplicitNull()
        );

        assertTrue(
                request.sortOrder().isAbsent()
        );

        assertValid(request);
    }

    // 30
    @Test
    void shouldAcceptDescriptionClearWithSortOrderUpdate() {

        UpdateModuleRequest request =
                new UpdateModuleRequest(
                        PatchField.absent(),
                        PatchField.of(null),
                        PatchField.of(5)
                );

        assertTrue(request.title().isAbsent());

        assertTrue(
                request.description().isExplicitNull()
        );

        assertValid(request);
    }

    // 31
    @Test
    void shouldRejectMultipleInvalidFields() {

        UpdateModuleRequest request =
                new UpdateModuleRequest(
                        PatchField.of("   "),
                        PatchField.of("A".repeat(10001)),
                        PatchField.of(0)
                );

        var violations = validator.validate(request);

        assertEquals(3, violations.size());

        assertInvalid(request, "titleValid");
        assertInvalid(request, "descriptionValid");
        assertInvalid(request, "sortOrderValid");
    }

    // 32
    @Test
    void shouldRejectNullTitleWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateModuleRequest(
                        null,
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    // 33
    @Test
    void shouldRejectNullDescriptionWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateModuleRequest(
                        PatchField.absent(),
                        null,
                        PatchField.absent()
                )
        );
    }

    // 34
    @Test
    void shouldRejectNullSortOrderWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateModuleRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        null
                )
        );
    }

    // 35
    @Test
    void shouldRedactRequestContentFromToString() {

        UpdateModuleRequest request =
                new UpdateModuleRequest(
                        PatchField.of("Private Module Title"),
                        PatchField.of("Private Description"),
                        PatchField.of(12345)
                );

        String result = request.toString();

        assertEquals(
                "UpdateModuleRequest[redacted]",
                result
        );

        assertFalse(result.contains("Private"));
        assertFalse(result.contains("12345"));
    }
}