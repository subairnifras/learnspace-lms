package com.learnspace.lms.dto.module;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CreateModuleRequestTest {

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

    private void assertValid(CreateModuleRequest request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(
            CreateModuleRequest request,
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

    @Test
    void shouldAcceptValidRequest() {

        assertValid(new CreateModuleRequest(
                "Introduction to Java",
                "Module description",
                1
        ));
    }

    @Test
    void shouldAcceptNullDescription() {

        assertValid(new CreateModuleRequest(
                "Introduction to Java",
                null,
                1
        ));
    }

    @Test
    void shouldNormalizeTitle() {

        CreateModuleRequest request =
                new CreateModuleRequest(
                        "  Introduction to Java  ",
                        null,
                        1
                );

        assertEquals(
                "Introduction to Java",
                request.title()
        );

        assertValid(request);
    }

    @Test
    void shouldPreserveDescriptionContent() {

        String description =
                "  Module description\n";

        CreateModuleRequest request =
                new CreateModuleRequest(
                        "Introduction to Java",
                        description,
                        1
                );

        assertEquals(
                description,
                request.description()
        );

        assertValid(request);
    }

    @Test
    void shouldRejectNullTitle() {

        assertInvalid(
                new CreateModuleRequest(
                        null, null, 1
                ),
                "title"
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertInvalid(
                new CreateModuleRequest(
                        "", null, 1
                ),
                "title"
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertInvalid(
                new CreateModuleRequest(
                        "   ", null, 1
                ),
                "title"
        );
    }

    @Test
    void shouldAcceptMaximumLengthTitle() {

        assertValid(new CreateModuleRequest(
                "A".repeat(255),
                null,
                1
        ));
    }

    @Test
    void shouldRejectTitleExceedingMaximumLength() {

        assertInvalid(
                new CreateModuleRequest(
                        "A".repeat(256),
                        null,
                        1
                ),
                "title"
        );
    }

    @Test
    void shouldAcceptUnicodeTitle() {

        assertValid(new CreateModuleRequest(
                "Java Programming \u2013 Introduction",
                null,
                1
        ));
    }

    @Test
    void shouldAcceptEmptyDescription() {

        assertValid(new CreateModuleRequest(
                "Module",
                "",
                1
        ));
    }

    @Test
    void shouldAcceptBlankDescription() {

        assertValid(new CreateModuleRequest(
                "Module",
                "   ",
                1
        ));
    }

    @Test
    void shouldAcceptMaximumLengthDescription() {

        assertValid(new CreateModuleRequest(
                "Module",
                "A".repeat(10000),
                1
        ));
    }

    @Test
    void shouldRejectDescr9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8() {

        assertInvalid(
                new CreateModuleRequest(
                        "Module",
                        "A".repeat(10001),
                        1
                ),
                "description"
        );
    }

    @Test
    void shouldRejectNullSortOrder() {

        assertInvalid(
                new CreateModuleRequest(
                        "Module",
                        null,
                        null
                ),
                "sortOrder"
        );
    }

    @Test
    void shouldRejectZeroSortOrder() {

        assertInvalid(
                new CreateModuleRequest(
                        "Module",
                        null,
                        0
                ),
                "sortOrder"
        );
    }

    @Test
    void shouldRejectNegativeSortOrder() {

        assertInvalid(
                new CreateModuleRequest(
                        "Module",
                        null,
                        -1
                ),
                "sortOrder"
        );
    }

    @Test
    void shouldRejectMinimumIntegerSortOrder() {

        assertInvalid(
                new CreateModuleRequest(
                        "Module",
                        null,
                        Integer.MIN_VALUE
                ),
                "sortOrder"
        );
    }

    @Test
    void shouldAcceptMinimumPositiveSortOrder() {

        assertValid(new CreateModuleRequest(
                "Module",
                null,
                1
        ));
    }

    @Test
    void shouldAcceptPositiveSortOrder() {

        assertValid(new CreateModuleRequest(
                "Module",
                null,
                25
        ));
    }

    @Test
    void shouldAcceptMaximumIntegerSortOrder() {

        assertValid(new CreateModuleRequest(
                "Module",
                null,
                Integer.MAX_VALUE
        ));
    }

    @Test
    void shouldPreserveSortOrder() {

        CreateModuleRequest request =
                new CreateModuleRequest(
                        "Module",
                        null,
                        15
                );

        assertEquals(
                Integer.valueOf(15),
                request.sortOrder()
        );

        assertValid(request);
    }

    @Test
    void shouldRejectMultipleInvalidFields() {

        CreateModuleRequest request =
                new CreateModuleRequest(
                        "   ",
                        "A".repeat(10001),
                        0
                );

        var violations = validator.validate(request);

        assertEquals(3, violations.size());

        assertInvalid(request, "title");
        assertInvalid(request, "description");
        assertInvalid(request, "sortOrder");
    }

    @Test
    void shouldRedactRequestContentFromToString() {

        CreateModuleRequest request =
                new CreateModuleRequest(
                        "Private Module Title",
                        "Private Module Description",
                        12345
                );

        String result = request.toString();

        assertEquals(
                "CreateModuleRequest[redacted]",
                result
        );

        assertFalse(result.contains("Private"));
        assertFalse(result.contains("12345"));
    }
}