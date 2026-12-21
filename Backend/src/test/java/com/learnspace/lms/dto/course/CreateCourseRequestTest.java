package com.learnspace.lms.dto.course;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CreateCourseRequestTest {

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

    private void assertValid(CreateCourseRequest request) {

        assertTrue(validator.validate(request).isEmpty());
    }

    private void assertInvalid(
            CreateCourseRequest request,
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

        assertValid(new CreateCourseRequest(
                "SE101",
                "Software Engineering",
                "Course description",
                "https://example.com/course.jpg"
        ));
    }

    @Test
    void shouldAcceptNullOptionalFields() {

        assertValid(new CreateCourseRequest(
                "SE101",
                "Software Engineering",
                null,
                null
        ));
    }

    @Test
    void shouldNormalizeCourseCode() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "  se101  ",
                        "Software Engineering",
                        null,
                        null
                );

        assertEquals("SE101", request.courseCode());
        assertValid(request);
    }

    @Test
    void shouldNormalizeTitle() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "SE101",
                        "  Software Engineering  ",
                        null,
                        null
                );

        assertEquals(
                "Software Engineering",
                request.title()
        );

        assertValid(request);
    }

    @Test
    void shouldNormalizeThumbnailUrl() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "SE101",
                        "Software Engineering",
                        null,
                        "  https://example.com/course.jpg  "
                );

        assertEquals(
                "https://example.com/course.jpg",
                request.thumbnailUrl()
        );

        assertValid(request);
    }

    @Test
    void shouldPreserveDescription() {

        String description = "  Course description\n";

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "SE101",
                        "Software Engineering",
                        description,
                        null
                );

        assertEquals(description, request.description());
        assertValid(request);
    }

    @Test
    void shouldRejectNullCourseCode() {

        assertInvalid(
                new CreateCourseRequest(
                        null, "Course", null, null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldRejectEmptyCourseCode() {

        assertInvalid(
                new CreateCourseRequest(
                        "", "Course", null, null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldRejectBlankCourseCode() {

        assertInvalid(
                new CreateCourseRequest(
                        "   ", "Course", null, null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldAcceptMaximumLengthCourseCode() {

        assertValid(new CreateCourseRequest(
                "A".repeat(50),
                "Course",
                null,
                null
        ));
    }

    @Test
    void shouldRejectCourseCodeExceedingMaximumLength() {

        assertInvalid(
                new CreateCourseRequest(
                        "A".repeat(51),
                        "Course",
                        null,
                        null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldAcceptHyphensAndUnderscores() {

        assertValid(new CreateCourseRequest(
                "SE-101_A",
                "Course",
                null,
                null
        ));
    }

    @Test
    void shouldAcceptNumericFirstCharacter() {

        assertValid(new CreateCourseRequest(
                "101-SE",
                "Course",
                null,
                null
        ));
    }

    @Test
    void shouldRejectInvalidCourseCodeCharacters() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE@101",
                        "Course",
                        null,
                        null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldRejectInternalCourseCodeWhitespace() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE 101",
                        "Course",
                        null,
                        null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldRMh4hfsi84LdbS4uS3jaSaNccc8kartkDJ() {

        assertInvalid(
                new CreateCourseRequest(
                        "-SE101",
                        "Course",
                        null,
                        null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldRejectCourseCodeStartingWithUnderscore() {

        assertInvalid(
                new CreateCourseRequest(
                        "_SE101",
                        "Course",
                        null,
                        null
                ),
                "courseCode"
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101", null, null, null
                ),
                "title"
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101", "", null, null
                ),
                "title"
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101", "   ", null, null
                ),
                "title"
        );
    }

    @Test
    void shouldAcceptMaximumLengthTitle() {

        assertValid(new CreateCourseRequest(
                "SE101",
                "A".repeat(255),
                null,
                null
        ));
    }

    @Test
    void shouldRejectTitleExceedingMaximumLength() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "A".repeat(256),
                        null,
                        null
                ),
                "title"
        );
    }

    @Test
    void shouldAcceptMaximumLengthDescription() {

        assertValid(new CreateCourseRequest(
                "SE101",
                "Course",
                "A".repeat(10000),
                null
        ));
    }

    @Test
    void shouldRejectDescr9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "Course",
                        "A".repeat(10001),
                        null
                ),
                "description"
        );
    }

    @Test
    void shouldAcceptEmptyDescription() {

        assertValid(new CreateCourseRequest(
                "SE101",
                "Course",
                "",
                null
        ));
    }

    @Test
    void shouldAcceptHttpThumbnailUrl() {

        assertValid(new CreateCourseRequest(
                "SE101",
                "Course",
                null,
                "http://example.com/course.jpg"
        ));
    }

    @Test
    void shouldRejectBlankThumbnailUrl() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "Course",
                        null,
                        "   "
                ),
                "thumbnailUrl"
        );
    }

    @Test
    void shouldRejectRelativeThumbnailUrl() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "Course",
                        null,
                        "/images/course.jpg"
                ),
                "thumbnailUrl"
        );
    }

    @Test
    void shouldRejectUnsupportedThumbnailUrlScheme() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "Course",
                        null,
                        "ftp://example.com/course.jpg"
                ),
                "thumbnailUrl"
        );
    }

    @Test
    void shouldAcceptMaximumLengthThumbnailUrl() {

        String prefix = "https://example.com/";

        String url = prefix
                + "a".repeat(2048 - prefix.length());

        assertValid(new CreateCourseRequest(
                "SE101",
                "Course",
                null,
                url
        ));
    }

    @Test
    void shouldRejectThumbnailUrlExceedingMaximumLength() {

        String prefix = "https://example.com/";

        String url = prefix
                + "a".repeat(2049 - prefix.length());

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "Course",
                        null,
                        url
                ),
                "thumbnailUrl"
        );
    }

    @Test
    void shouldRejectThumbnailUrlWithCredentials() {

        assertInvalid(
                new CreateCourseRequest(
                        "SE101",
                        "Course",
                        null,
                        "https://user:password@example.com/image.jpg"
                ),
                "thumbnailUrl"
        );
    }

    @Test
    void shouldRedactRequestContentFromToString() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "SE101",
                        "Private Course Title",
                        "Private Description",
                        "https://example.com/private.jpg"
                );

        assertEquals(
                "CreateCourseRequest[redacted]",
                request.toString()
        );

        assertFalse(
                request.toString().contains("Private")
        );

        assertFalse(
                request.toString().contains("SE101")
        );
    }
}