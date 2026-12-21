package com.learnspace.lms.dto.course;

import com.learnspace.lms.dto.common.PatchField;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpdateCourseRequestTest {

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

    private void assertValid(UpdateCourseRequest request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(
            UpdateCourseRequest request,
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

    private UpdateCourseRequest withCourseCode(
            String value
    ) {

        return new UpdateCourseRequest(
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateCourseRequest withTitle(
            String value
    ) {

        return new UpdateCourseRequest(
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateCourseRequest withDescription(
            String value
    ) {

        return new UpdateCourseRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent()
        );
    }

    private UpdateCourseRequest withThumbnailUrl(
            String value
    ) {

        return new UpdateCourseRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value)
        );
    }

    @Test
    void shouldAcceptAllValidFields() {

        assertValid(new UpdateCourseRequest(
                PatchField.of("SE101"),
                PatchField.of("Software Engineering"),
                PatchField.of("Updated description"),
                PatchField.of(
                        "https://example.com/course.jpg"
                )
        ));
    }

    @Test
    void shouldRejectEmptyPatch() {

        assertInvalid(
                new UpdateCourseRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                ),
                "updatePresent"
        );
    }

    @Test
    void shouldAcceptCourseCodeOnly() {

        assertValid(withCourseCode("SE101"));
    }

    @Test
    void shouldAcceptTitleOnly() {

        assertValid(withTitle("Updated Course"));
    }

    @Test
    void shouldAcceptDescriptionOnly() {

        assertValid(withDescription(
                "Updated description"
        ));
    }

    @Test
    void shouldAcceptThumbnailUrlOnly() {

        assertValid(withThumbnailUrl(
                "https://example.com/course.jpg"
        ));
    }

    @Test
    void shouldPreserveOmittedFields() {

        UpdateCourseRequest request =
                withTitle("Updated Course");

        assertTrue(request.courseCode().isAbsent());
        assertTrue(request.description().isAbsent());
        assertTrue(request.thumbnailUrl().isAbsent());

        assertTrue(request.title().present());

        assertEquals(
                "Updated Course",
                request.title().value()
        );

        assertValid(request);
    }

    @Test
    void shouldNormalizeCourseCode() {

        UpdateCourseRequest request =
                withCourseCode("  se101  ");

        assertEquals(
                "SE101",
                request.courseCode().value()
        );

        assertValid(request);
    }

    @Test
    void shouldNormalizeTitle() {

        UpdateCourseRequest request =
                withTitle("  Updated Course  ");

        assertEquals(
                "Updated Course",
                request.title().value()
        );

        assertValid(request);
    }

    @Test
    void shouldNormalizeThumbnailUrl() {

        UpdateCourseRequest request =
                withThumbnailUrl(
                        "  https://example.com/course.jpg  "
                );

        assertEquals(
                "https://example.com/course.jpg",
                request.thumbnailUrl().value()
        );

        assertValid(request);
    }

    @Test
    void shouldPreserveDescriptionContent() {

        String description =
                "  Updated description\n";

        UpdateCourseRequest request =
                withDescription(description);

        assertEquals(
                description,
                request.description().value()
        );

        assertValid(request);
    }

    @Test
    void shouldRejectExplicitNullCourseCode() {

        assertInvalid(
                withCourseCode(null),
                "courseCodeValid"
        );
    }

    @Test
    void shouldRejectEmptyCourseCode() {

        assertInvalid(
                withCourseCode(""),
                "courseCodeValid"
        );
    }

    @Test
    void shouldRejectBlankCourseCode() {

        assertInvalid(
                withCourseCode("   "),
                "courseCodeValid"
        );
    }

    @Test
    void shouldAcceptMaximumLengthCourseCode() {

        assertValid(withCourseCode(
                "A".repeat(50)
        ));
    }

    @Test
    void shouldRejectCourseCodeExceedingMaximumLength() {

        assertInvalid(
                withCourseCode("A".repeat(51)),
                "courseCodeValid"
        );
    }

    @Test
    void shouldAcceptHyphensAndUnderscores() {

        assertValid(withCourseCode("SE-101_A"));
    }

    @Test
    void shouldAcceptNumericFirstCharacter() {

        assertValid(withCourseCode("101-SE"));
    }

    @Test
    void shouldRejectInvalidCourseCodeCharacters() {

        assertInvalid(
                withCourseCode("SE@101"),
                "courseCodeValid"
        );
    }

    @Test
    void shouldRejectInternalCourseCodeWhitespace() {

        assertInvalid(
                withCourseCode("SE 101"),
                "courseCodeValid"
        );
    }

    @Test
    void shouldRMh4hfsi84LdbS4uS3jaSaNccc8kartkDJ() {

        assertInvalid(
                withCourseCode("-SE101"),
                "courseCodeValid"
        );
    }

    @Test
    void shouldRejectCourseCodeStartingWithUnderscore() {

        assertInvalid(
                withCourseCode("_SE101"),
                "courseCodeValid"
        );
    }

    @Test
    void shouldRejectExplicitNullTitle() {

        assertInvalid(
                withTitle(null),
                "titleValid"
        );
    }

    @Test
    void shouldRejectEmptyTitle() {

        assertInvalid(
                withTitle(""),
                "titleValid"
        );
    }

    @Test
    void shouldRejectBlankTitle() {

        assertInvalid(
                withTitle("   "),
                "titleValid"
        );
    }

    @Test
    void shouldAcceptMaximumLengthTitle() {

        assertValid(withTitle(
                "A".repeat(255)
        ));
    }

    @Test
    void shouldRejectTitleExceedingMaximumLength() {

        assertInvalid(
                withTitle("A".repeat(256)),
                "titleValid"
        );
    }

    @Test
    void shouldAcceptExplicitNullDescription() {

        UpdateCourseRequest request =
                withDescription(null);

        assertTrue(
                request.description().isExplicitNull()
        );

        assertValid(request);
    }

    @Test
    void shouldAcceptEmptyDescription() {

        assertValid(withDescription(""));
    }

    @Test
    void shouldAcceptMaximumLengthDescription() {

        assertValid(withDescription(
                "A".repeat(10000)
        ));
    }

    @Test
    void shouldRejectDescr9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8() {

        assertInvalid(
                withDescription("A".repeat(10001)),
                "descriptionValid"
        );
    }

    @Test
    void shouldAcceptExplicitNullThumbnailUrl() {

        UpdateCourseRequest request =
                withThumbnailUrl(null);

        assertTrue(
                request.thumbnailUrl().isExplicitNull()
        );

        assertValid(request);
    }

    @Test
    void shouldAcceptHttpThumbnailUrl() {

        assertValid(withThumbnailUrl(
                "http://example.com/course.jpg"
        ));
    }

    @Test
    void shouldRejectEmptyThumbnailUrl() {

        assertInvalid(
                withThumbnailUrl(""),
                "thumbnailUrlValid"
        );
    }

    @Test
    void shouldRejectBlankThumbnailUrl() {

        assertInvalid(
                withThumbnailUrl("   "),
                "thumbnailUrlValid"
        );
    }

    @Test
    void shouldRejectRelativeThumbnailUrl() {

        assertInvalid(
                withThumbnailUrl("/images/course.jpg"),
                "thumbnailUrlValid"
        );
    }

    @Test
    void shouldRejectUnsupportedThumbnailUrlScheme() {

        assertInvalid(
                withThumbnailUrl(
                        "ftp://example.com/course.jpg"
                ),
                "thumbnailUrlValid"
        );
    }

    @Test
    void shouldRejectThumbnailUrlWithCredentials() {

        assertInvalid(
                withThumbnailUrl(
                        "https://user:password@example.com/image.jpg"
                ),
                "thumbnailUrlValid"
        );
    }

    @Test
    void shouldAcceptMaximumLengthThumbnailUrl() {

        String prefix = "https://example.com/";

        String url = prefix
                + "a".repeat(2048 - prefix.length());

        assertValid(withThumbnailUrl(url));
    }

    @Test
    void shouldRejectThumbnailUrlExceedingMaximumLength() {

        String prefix = "https://example.com/";

        String url = prefix
                + "a".repeat(2049 - prefix.length());

        assertInvalid(
                withThumbnailUrl(url),
                "thumbnailUrlValid"
        );
    }

    @Test
    void shouldAcceptClearingBothNullableFields() {

        UpdateCourseRequest request =
                new UpdateCourseRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.of(null),
                        PatchField.of(null)
                );

        assertTrue(
                request.description().isExplicitNull()
        );

        assertTrue(
                request.thumbnailUrl().isExplicitNull()
        );

        assertValid(request);
    }

    @Test
    void shouldRejectMultipleInvalidFields() {

        UpdateCourseRequest request =
                new UpdateCourseRequest(
                        PatchField.of(null),
                        PatchField.of(" "),
                        PatchField.of("A".repeat(10001)),
                        PatchField.of("invalid-url")
                );

        var violations = validator.validate(request);

        assertEquals(4, violations.size());

        assertInvalid(request, "courseCodeValid");
        assertInvalid(request, "titleValid");
        assertInvalid(request, "descriptionValid");
        assertInvalid(request, "thumbnailUrlValid");
    }

    @Test
    void shouldRejectNullCourseCodeWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateCourseRequest(
                        null,
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    @Test
    void shouldRejectNullTitleWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateCourseRequest(
                        PatchField.absent(),
                        null,
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    @Test
    void shouldRejectNullDescriptionWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateCourseRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        null,
                        PatchField.absent()
                )
        );
    }

    @Test
    void shouldRejectNullThumbnailUrlWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateCourseRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        null
                )
        );
    }

    @Test
    void shouldRedactRequestContentFromToString() {

        UpdateCourseRequest request =
                new UpdateCourseRequest(
                        PatchField.of("SE101"),
                        PatchField.of("Private Course Title"),
                        PatchField.of("Private Description"),
                        PatchField.of(
                                "https://example.com/private.jpg"
                        )
                );

        String result = request.toString();

        assertEquals(
                "UpdateCourseRequest[redacted]",
                result
        );

        assertFalse(result.contains("SE101"));
        assertFalse(result.contains("Private"));
        assertFalse(result.contains("example.com"));
    }
}