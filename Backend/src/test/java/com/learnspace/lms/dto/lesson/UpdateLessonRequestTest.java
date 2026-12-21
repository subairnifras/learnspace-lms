package com.learnspace.lms.dto.lesson;

import com.learnspace.lms.dto.common.PatchField;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpdateLessonRequestTest {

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

    private void assertValid(UpdateLessonRequest request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(
            UpdateLessonRequest request,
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

    private UpdateLessonRequest withTitle(String value) {

        return new UpdateLessonRequest(
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateLessonRequest withContent(String value) {

        return new UpdateLessonRequest(
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateLessonRequest withVideoUrl(String value) {

        return new UpdateLessonRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateLessonRequest withResourceUrl(String value) {

        return new UpdateLessonRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent(),
                PatchField.absent()
        );
    }

    private UpdateLessonRequest withDuration(Integer value) {

        return new UpdateLessonRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value),
                PatchField.absent()
        );
    }

    private UpdateLessonRequest withSortOrder(Integer value) {

        return new UpdateLessonRequest(
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.absent(),
                PatchField.of(value)
        );
    }

    private String createUrl(int length) {

        String prefix = "https://example.com/";

        return prefix + "a".repeat(
                length - prefix.length()
        );
    }

    // 01
    @Test
    void shouldAcceptAllValidFields() {

        assertValid(new UpdateLessonRequest(
                PatchField.of("Updated Lesson"),
                PatchField.of("Updated content"),
                PatchField.of("https://example.com/video"),
                PatchField.of("https://example.com/resource"),
                PatchField.of(30),
                PatchField.of(2)
        ));
    }

    // 02
    @Test
    void shouldRejectEmptyPatch() {

        assertInvalid(
                new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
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

        assertValid(withTitle("Updated Lesson"));
    }

    // 04
    @Test
    void shouldAcceptContentOnly() {

        assertValid(withContent("Updated content"));
    }

    // 05
    @Test
    void shouldAcceptVideoUrlOnly() {

        assertValid(withVideoUrl(
                "https://example.com/video"
        ));
    }

    // 06
    @Test
    void shouldAcceptResourceUrlOnly() {

        assertValid(withResourceUrl(
                "https://example.com/resource"
        ));
    }

    // 07
    @Test
    void shouldAcceptDurationOnly() {

        assertValid(withDuration(30));
    }

    // 08
    @Test
    void shouldAcceptSortOrderOnly() {

        assertValid(withSortOrder(2));
    }

    // 09
    @Test
    void shouldPreserveOmittedFields() {

        UpdateLessonRequest request =
                withTitle("Updated Lesson");

        assertTrue(request.title().present());
        assertTrue(request.content().isAbsent());
        assertTrue(request.videoUrl().isAbsent());
        assertTrue(request.resourceUrl().isAbsent());
        assertTrue(request.durationMinutes().isAbsent());
        assertTrue(request.sortOrder().isAbsent());

        assertEquals(
                "Updated Lesson",
                request.title().value()
        );

        assertValid(request);
    }

    // 10
    @Test
    void shouldNormalizeTitle() {

        UpdateLessonRequest request =
                withTitle("  Updated Lesson  ");

        assertEquals(
                "Updated Lesson",
                request.title().value()
        );

        assertValid(request);
    }

    // 11
    @Test
    void shouldPreserveContent() {

        String content = "  Updated content\n";

        UpdateLessonRequest request =
                withContent(content);

        assertEquals(
                content,
                request.content().value()
        );

        assertValid(request);
    }

    // 12
    @Test
    void shouldNormalizeVideoUrl() {

        UpdateLessonRequest request =
                withVideoUrl(
                        "  https://example.com/video  "
                );

        assertEquals(
                "https://example.com/video",
                request.videoUrl().value()
        );

        assertValid(request);
    }

    // 13
    @Test
    void shouldNormalizeResourceUrl() {

        UpdateLessonRequest request =
                withResourceUrl(
                        "  https://example.com/resource  "
                );

        assertEquals(
                "https://example.com/resource",
                request.resourceUrl().value()
        );

        assertValid(request);
    }

    // 14
    @Test
    void shouldRejectExplicitNullTitle() {

        assertInvalid(
                withTitle(null),
                "titleValid"
        );
    }

    // 15
    @Test
    void shouldRejectEmptyTitle() {

        assertInvalid(
                withTitle(""),
                "titleValid"
        );
    }

    // 16
    @Test
    void shouldRejectBlankTitle() {

        assertInvalid(
                withTitle("   "),
                "titleValid"
        );
    }

    // 17
    @Test
    void shouldAcceptMaximumLengthTitle() {

        assertValid(withTitle("A".repeat(255)));
    }

    // 18
    @Test
    void shouldRejectTitleExceedingMaximumLength() {

        assertInvalid(
                withTitle("A".repeat(256)),
                "titleValid"
        );
    }

    // 19
    @Test
    void shouldAcceptUnicodeTitle() {

        assertValid(withTitle(
                "Java Programming \u2013 Introduction"
        ));
    }

    // 20
    @Test
    void shouldAcceptExplicitNullContent() {

        UpdateLessonRequest request =
                withContent(null);

        assertTrue(
                request.content().isExplicitNull()
        );

        assertValid(request);
    }

    // 21
    @Test
    void shouldAcceptEmptyContent() {

        assertValid(withContent(""));
    }

    // 22
    @Test
    void shouldAcceptBlankContent() {

        assertValid(withContent("   "));
    }

    // 23
    @Test
    void shouldAcceptMaximumLengthContent() {

        assertValid(withContent(
                "A".repeat(100000)
        ));
    }

    // 24
    @Test
    void shouldRejectContentExceedingMaximumLength() {

        assertInvalid(
                withContent("A".repeat(100001)),
                "contentValid"
        );
    }

    // 25
    @Test
    void shouldAcceptExplicitNullVideoUrl() {

        UpdateLessonRequest request =
                withVideoUrl(null);

        assertTrue(
                request.videoUrl().isExplicitNull()
        );

        assertValid(request);
    }

    // 26
    @Test
    void shouldAcceptHttpsVideoUrl() {

        assertValid(withVideoUrl(
                "https://example.com/video"
        ));
    }

    // 27
    @Test
    void shouldAcceptHttpVideoUrl() {

        assertValid(withVideoUrl(
                "http://example.com/video"
        ));
    }

    // 28
    @Test
    void shouldRejectEmptyVideoUrl() {

        assertInvalid(
                withVideoUrl(""),
                "videoUrlValid"
        );
    }

    // 29
    @Test
    void shouldRejectBlankVideoUrl() {

        assertInvalid(
                withVideoUrl("   "),
                "videoUrlValid"
        );
    }

    // 30
    @Test
    void shouldRejectRelativeVideoUrl() {

        assertInvalid(
                withVideoUrl("/videos/lesson"),
                "videoUrlValid"
        );
    }

    // 31
    @Test
    void shouldRejectUnsupportedVideoUrlScheme() {

        assertInvalid(
                withVideoUrl("ftp://example.com/video"),
                "videoUrlValid"
        );
    }

    // 32
    @Test
    void shouldRejectVideoUrlContainingCredentials() {

        assertInvalid(
                withVideoUrl(
                        "https://user:password@example.com/video"
                ),
                "videoUrlValid"
        );
    }

    // 33
    @Test
    void shouldAcceptMaximumLengthVideoUrl() {

        assertValid(withVideoUrl(createUrl(2048)));
    }

    // 34
    @Test
    void shouldRejectVideoUrlExceedingMaximumLength() {

        assertInvalid(
                withVideoUrl(createUrl(2049)),
                "videoUrlValid"
        );
    }

    // 35
    @Test
    void shouldAcceptExplicitNullResourceUrl() {

        UpdateLessonRequest request =
                withResourceUrl(null);

        assertTrue(
                request.resourceUrl().isExplicitNull()
        );

        assertValid(request);
    }

    // 36
    @Test
    void shouldAcceptHttpsResourceUrl() {

        assertValid(withResourceUrl(
                "https://example.com/resource"
        ));
    }

    // 37
    @Test
    void shouldAcceptHttpResourceUrl() {

        assertValid(withResourceUrl(
                "http://example.com/resource"
        ));
    }

    // 38
    @Test
    void shouldRejectEmptyResourceUrl() {

        assertInvalid(
                withResourceUrl(""),
                "resourceUrlValid"
        );
    }

    // 39
    @Test
    void shouldRejectBlankResourceUrl() {

        assertInvalid(
                withResourceUrl("   "),
                "resourceUrlValid"
        );
    }

    // 40
    @Test
    void shouldRejectRelativeResourceUrl() {

        assertInvalid(
                withResourceUrl("/resources/lesson"),
                "resourceUrlValid"
        );
    }

    // 41
    @Test
    void shouldRejectUnsupportedResourceUrlScheme() {

        assertInvalid(
                withResourceUrl(
                        "ftp://example.com/resource"
                ),
                "resourceUrlValid"
        );
    }

    // 42
    @Test
    void shouldRejectResourceUrlContainingCredentials() {

        assertInvalid(
                withResourceUrl(
                        "https://user:password@example.com/resource"
                ),
                "resourceUrlValid"
        );
    }

    // 43
    @Test
    void shouldAcceptMaximumLengthResourceUrl() {

        assertValid(withResourceUrl(createUrl(2048)));
    }

    // 44
    @Test
    void shouldRejectResourceUrlExceedingMaximumLength() {

        assertInvalid(
                withResourceUrl(createUrl(2049)),
                "resourceUrlValid"
        );
    }

    // 45
    @Test
    void shouldRejectExplicitNullDuration() {

        assertInvalid(
                withDuration(null),
                "durationMinutesValid"
        );
    }

    // 46
    @Test
    void shouldAcceptZeroDuration() {

        assertValid(withDuration(0));
    }

    // 47
    @Test
    void shouldAcceptPositiveDuration() {

        assertValid(withDuration(30));
    }

    // 48
    @Test
    void shouldRejectNegativeDuration() {

        assertInvalid(
                withDuration(-1),
                "durationMinutesValid"
        );
    }

    // 49
    @Test
    void shouldRejectMinimumIntegerDuration() {

        assertInvalid(
                withDuration(Integer.MIN_VALUE),
                "durationMinutesValid"
        );
    }

    // 50
    @Test
    void shouldAcceptMaximumIntegerDuration() {

        assertValid(withDuration(
                Integer.MAX_VALUE
        ));
    }

    // 51
    @Test
    void shouldPreserveDuration() {

        UpdateLessonRequest request =
                withDuration(45);

        assertEquals(
                Integer.valueOf(45),
                request.durationMinutes().value()
        );

        assertValid(request);
    }

    // 52
    @Test
    void shouldRejectExplicitNullSortOrder() {

        assertInvalid(
                withSortOrder(null),
                "sortOrderValid"
        );
    }

    // 53
    @Test
    void shouldRejectZeroSortOrder() {

        assertInvalid(
                withSortOrder(0),
                "sortOrderValid"
        );
    }

    // 54
    @Test
    void shouldRejectNegativeSortOrder() {

        assertInvalid(
                withSortOrder(-1),
                "sortOrderValid"
        );
    }

    // 55
    @Test
    void shouldRejectMinimumIntegerSortOrder() {

        assertInvalid(
                withSortOrder(Integer.MIN_VALUE),
                "sortOrderValid"
        );
    }

    // 56
    @Test
    void shouldAcceptMinimumPositiveSortOrder() {

        assertValid(withSortOrder(1));
    }

    // 57
    @Test
    void shouldAcceptPositiveSortOrder() {

        assertValid(withSortOrder(25));
    }

    // 58
    @Test
    void shouldAcceptMaximumIntegerSortOrder() {

        assertValid(withSortOrder(
                Integer.MAX_VALUE
        ));
    }

    // 59
    @Test
    void shouldPreserveSortOrder() {

        UpdateLessonRequest request =
                withSortOrder(15);

        assertEquals(
                Integer.valueOf(15),
                request.sortOrder().value()
        );

        assertValid(request);
    }

    // 60
    @Test
    void shouldAcceptClearingAllNullableFields() {

        UpdateLessonRequest request =
                new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.of(null),
                        PatchField.of(null),
                        PatchField.of(null),
                        PatchField.absent(),
                        PatchField.absent()
                );

        assertTrue(request.content().isExplicitNull());
        assertTrue(request.videoUrl().isExplicitNull());
        assertTrue(request.resourceUrl().isExplicitNull());

        assertTrue(request.title().isAbsent());
        assertTrue(request.durationMinutes().isAbsent());
        assertTrue(request.sortOrder().isAbsent());

        assertValid(request);
    }

    // 61
    @Test
    void shouldAcceptMixedUpdatesAndClears() {

        UpdateLessonRequest request =
                new UpdateLessonRequest(
                        PatchField.of("Updated Lesson"),
                        PatchField.of(null),
                        PatchField.of(
                                "https://example.com/video"
                        ),
                        PatchField.of(null),
                        PatchField.of(0),
                        PatchField.absent()
                );

        assertTrue(request.content().isExplicitNull());
        assertTrue(request.resourceUrl().isExplicitNull());
        assertTrue(request.sortOrder().isAbsent());

        assertEquals(
                Integer.valueOf(0),
                request.durationMinutes().value()
        );

        assertValid(request);
    }

    // 62
    @Test
    void shouldRejectMultipleInvalidFields() {

        UpdateLessonRequest request =
                new UpdateLessonRequest(
                        PatchField.of("   "),
                        PatchField.of("A".repeat(100001)),
                        PatchField.of("ftp://example.com/video"),
                        PatchField.of("/resources/lesson"),
                        PatchField.of(-1),
                        PatchField.of(0)
                );

        var violations = validator.validate(request);

        assertEquals(6, violations.size());

        assertInvalid(request, "titleValid");
        assertInvalid(request, "contentValid");
        assertInvalid(request, "videoUrlValid");
        assertInvalid(request, "resourceUrlValid");
        assertInvalid(request, "durationMinutesValid");
        assertInvalid(request, "sortOrderValid");
    }

    // 63
    @Test
    void shouldRejectNullTitleWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateLessonRequest(
                        null,
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    // 64
    @Test
    void shouldRejectNullContentWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateLessonRequest(
                        PatchField.absent(),
                        null,
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    // 65
    @Test
    void shouldRejectNullVideoUrlWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        null,
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    // 66
    @Test
    void shouldRejectNullResourceUrlWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        null,
                        PatchField.absent(),
                        PatchField.absent()
                )
        );
    }

    // 67
    @Test
    void shouldRejectNullDurationWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        null,
                        PatchField.absent()
                )
        );
    }

    // 68
    @Test
    void shouldRejectNullSortOrderWrapper() {

        assertThrows(
                NullPointerException.class,
                () -> new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        null
                )
        );
    }

    // 69
    @Test
    void shouldRedactRequestContentFromToString() {

        UpdateLessonRequest request =
                new UpdateLessonRequest(
                        PatchField.of("Private Lesson Title"),
                        PatchField.of("Private Lesson Content"),
                        PatchField.of(
                                "https://example.com/private-video"
                        ),
                        PatchField.of(
                                "https://example.com/private-resource"
                        ),
                        PatchField.of(12345),
                        PatchField.of(67890)
                );

        String result = request.toString();

        assertEquals(
                "UpdateLessonRequest[redacted]",
                result
        );

        assertFalse(result.contains("Private"));
        assertFalse(result.contains("example.com"));
        assertFalse(result.contains("12345"));
        assertFalse(result.contains("67890"));
    }
}