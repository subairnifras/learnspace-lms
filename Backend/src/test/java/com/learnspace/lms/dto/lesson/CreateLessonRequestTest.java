package com.learnspace.lms.dto.lesson;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CreateLessonRequestTest {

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

    private void assertValid(CreateLessonRequest request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(
            CreateLessonRequest request,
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

    private CreateLessonRequest withTitle(String value) {

        return new CreateLessonRequest(
                value, null, null, null, 0, 1
        );
    }

    private CreateLessonRequest withContent(String value) {

        return new CreateLessonRequest(
                "Lesson", value, null, null, 0, 1
        );
    }

    private CreateLessonRequest withVideoUrl(String value) {

        return new CreateLessonRequest(
                "Lesson", null, value, null, 0, 1
        );
    }

    private CreateLessonRequest withResourceUrl(String value) {

        return new CreateLessonRequest(
                "Lesson", null, null, value, 0, 1
        );
    }

    private CreateLessonRequest withDuration(Integer value) {

        return new CreateLessonRequest(
                "Lesson", null, null, null, value, 1
        );
    }

    private CreateLessonRequest withSortOrder(Integer value) {

        return new CreateLessonRequest(
                "Lesson", null, null, null, 0, value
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

        assertValid(new CreateLessonRequest(
                "Introduction to Java",
                "Lesson content",
                "https://example.com/video",
                "https://example.com/resource",
                30,
                1
        ));
    }

    // 02
    @Test
    void shouldAcceptNullOptionalFields() {

        assertValid(new CreateLessonRequest(
                "Lesson", null, null, null, 0, 1
        ));
    }

    // 03
    @Test
    void shouldNormalizeTitle() {

        CreateLessonRequest request =
                withTitle("  Introduction to Java  ");

        assertEquals(
                "Introduction to Java",
                request.title()
        );

        assertValid(request);
    }

    // 04
    @Test
    void shouldPreserveContent() {

        String content = "  Lesson content\n";

        CreateLessonRequest request =
                withContent(content);

        assertEquals(content, request.content());

        assertValid(request);
    }

    // 05
    @Test
    void shouldNormalizeVideoUrl() {

        CreateLessonRequest request =
                withVideoUrl(
                        "  https://example.com/video  "
                );

        assertEquals(
                "https://example.com/video",
                request.videoUrl()
        );

        assertValid(request);
    }

    // 06
    @Test
    void shouldNormalizeResourceUrl() {

        CreateLessonRequest request =
                withResourceUrl(
                        "  https://example.com/resource  "
                );

        assertEquals(
                "https://example.com/resource",
                request.resourceUrl()
        );

        assertValid(request);
    }

    // 07
    @Test
    void shouldRejectNullTitle() {

        assertInvalid(withTitle(null), "title");
    }

    // 08
    @Test
    void shouldRejectEmptyTitle() {

        assertInvalid(withTitle(""), "title");
    }

    // 09
    @Test
    void shouldRejectBlankTitle() {

        assertInvalid(withTitle("   "), "title");
    }

    // 10
    @Test
    void shouldAcceptMaximumLengthTitle() {

        assertValid(withTitle("A".repeat(255)));
    }

    // 11
    @Test
    void shouldRejectTitleExceedingMaximumLength() {

        assertInvalid(
                withTitle("A".repeat(256)),
                "title"
        );
    }

    // 12
    @Test
    void shouldAcceptUnicodeTitle() {

        assertValid(withTitle(
                "Java Programming \u2013 Introduction"
        ));
    }

    // 13
    @Test
    void shouldAcceptEmptyContent() {

        assertValid(withContent(""));
    }

    // 14
    @Test
    void shouldAcceptBlankContent() {

        assertValid(withContent("   "));
    }

    // 15
    @Test
    void shouldAcceptMaximumLengthContent() {

        assertValid(withContent(
                "A".repeat(100000)
        ));
    }

    // 16
    @Test
    void shouldRejectContentExceedingMaximumLength() {

        assertInvalid(
                withContent("A".repeat(100001)),
                "content"
        );
    }

    // 17
    @Test
    void shouldAcceptHttpsVideoUrl() {

        assertValid(withVideoUrl(
                "https://example.com/video"
        ));
    }

    // 18
    @Test
    void shouldAcceptHttpVideoUrl() {

        assertValid(withVideoUrl(
                "http://example.com/video"
        ));
    }

    // 19
    @Test
    void shouldRejectEmptyVideoUrl() {

        assertInvalid(
                withVideoUrl(""),
                "videoUrl"
        );
    }

    // 20
    @Test
    void shouldRejectBlankVideoUrl() {

        assertInvalid(
                withVideoUrl("   "),
                "videoUrl"
        );
    }

    // 21
    @Test
    void shouldRejectRelativeVideoUrl() {

        assertInvalid(
                withVideoUrl("/videos/lesson"),
                "videoUrl"
        );
    }

    // 22
    @Test
    void shouldRejectUnsupportedVideoUrlScheme() {

        assertInvalid(
                withVideoUrl("ftp://example.com/video"),
                "videoUrl"
        );
    }

    // 23
    @Test
    void shouldRejectVideoUrlContainingCredentials() {

        assertInvalid(
                withVideoUrl(
                        "https://user:password@example.com/video"
                ),
                "videoUrl"
        );
    }

    // 24
    @Test
    void shouldAcceptMaximumLengthVideoUrl() {

        assertValid(withVideoUrl(createUrl(2048)));
    }

    // 25
    @Test
    void shouldRejectVideoUrlExceedingMaximumLength() {

        assertInvalid(
                withVideoUrl(createUrl(2049)),
                "videoUrl"
        );
    }

    // 26
    @Test
    void shouldAcceptHttpsResourceUrl() {

        assertValid(withResourceUrl(
                "https://example.com/resource"
        ));
    }

    // 27
    @Test
    void shouldAcceptHttpResourceUrl() {

        assertValid(withResourceUrl(
                "http://example.com/resource"
        ));
    }

    // 28
    @Test
    void shouldRejectEmptyResourceUrl() {

        assertInvalid(
                withResourceUrl(""),
                "resourceUrl"
        );
    }

    // 29
    @Test
    void shouldRejectBlankResourceUrl() {

        assertInvalid(
                withResourceUrl("   "),
                "resourceUrl"
        );
    }

    // 30
    @Test
    void shouldRejectRelativeResourceUrl() {

        assertInvalid(
                withResourceUrl("/resources/lesson"),
                "resourceUrl"
        );
    }

    // 31
    @Test
    void shouldRejectUnsupportedResourceUrlScheme() {

        assertInvalid(
                withResourceUrl(
                        "ftp://example.com/resource"
                ),
                "resourceUrl"
        );
    }

    // 32
    @Test
    void shouldRejectResourceUrlContainingCredentials() {

        assertInvalid(
                withResourceUrl(
                        "https://user:password@example.com/resource"
                ),
                "resourceUrl"
        );
    }

    // 33
    @Test
    void shouldAcceptMaximumLengthResourceUrl() {

        assertValid(withResourceUrl(createUrl(2048)));
    }

    // 34
    @Test
    void shouldRejectResourceUrlExceedingMaximumLength() {

        assertInvalid(
                withResourceUrl(createUrl(2049)),
                "resourceUrl"
        );
    }

    // 35
    @Test
    void shouldRejectNullDuration() {

        assertInvalid(
                withDuration(null),
                "durationMinutes"
        );
    }

    // 36
    @Test
    void shouldAcceptZeroDuration() {

        assertValid(withDuration(0));
    }

    // 37
    @Test
    void shouldAcceptPositiveDuration() {

        assertValid(withDuration(30));
    }

    // 38
    @Test
    void shouldRejectNegativeDuration() {

        assertInvalid(
                withDuration(-1),
                "durationMinutes"
        );
    }

    // 39
    @Test
    void shouldRejectMinimumIntegerDuration() {

        assertInvalid(
                withDuration(Integer.MIN_VALUE),
                "durationMinutes"
        );
    }

    // 40
    @Test
    void shouldAcceptMaximumIntegerDuration() {

        assertValid(withDuration(
                Integer.MAX_VALUE
        ));
    }

    // 41
    @Test
    void shouldPreserveDuration() {

        CreateLessonRequest request =
                withDuration(45);

        assertEquals(
                Integer.valueOf(45),
                request.durationMinutes()
        );

        assertValid(request);
    }

    // 42
    @Test
    void shouldRejectNullSortOrder() {

        assertInvalid(
                withSortOrder(null),
                "sortOrder"
        );
    }

    // 43
    @Test
    void shouldRejectZeroSortOrder() {

        assertInvalid(
                withSortOrder(0),
                "sortOrder"
        );
    }

    // 44
    @Test
    void shouldRejectNegativeSortOrder() {

        assertInvalid(
                withSortOrder(-1),
                "sortOrder"
        );
    }

    // 45
    @Test
    void shouldRejectMinimumIntegerSortOrder() {

        assertInvalid(
                withSortOrder(Integer.MIN_VALUE),
                "sortOrder"
        );
    }

    // 46
    @Test
    void shouldAcceptMinimumPositiveSortOrder() {

        assertValid(withSortOrder(1));
    }

    // 47
    @Test
    void shouldAcceptPositiveSortOrder() {

        assertValid(withSortOrder(25));
    }

    // 48
    @Test
    void shouldAcceptMaximumIntegerSortOrder() {

        assertValid(withSortOrder(
                Integer.MAX_VALUE
        ));
    }

    // 49
    @Test
    void shouldPreserveSortOrder() {

        CreateLessonRequest request =
                withSortOrder(15);

        assertEquals(
                Integer.valueOf(15),
                request.sortOrder()
        );

        assertValid(request);
    }

    // 50
    @Test
    void shouldRejectMultipleInvalidFields() {

        CreateLessonRequest request =
                new CreateLessonRequest(
                        "   ",
                        "A".repeat(100001),
                        "ftp://example.com/video",
                        "/resources/lesson",
                        -1,
                        0
                );

        var violations = validator.validate(request);

        assertEquals(6, violations.size());

        assertInvalid(request, "title");
        assertInvalid(request, "content");
        assertInvalid(request, "videoUrl");
        assertInvalid(request, "resourceUrl");
        assertInvalid(request, "durationMinutes");
        assertInvalid(request, "sortOrder");
    }

    // 51
    @Test
    void shouldRedactRequestContentFromToString() {

        CreateLessonRequest request =
                new CreateLessonRequest(
                        "Private Lesson Title",
                        "Private Lesson Content",
                        "https://example.com/private-video",
                        "https://example.com/private-resource",
                        12345,
                        67890
                );

        String result = request.toString();

        assertEquals(
                "CreateLessonRequest[redacted]",
                result
        );

        assertFalse(result.contains("Private"));
        assertFalse(result.contains("example.com"));
        assertFalse(result.contains("12345"));
        assertFalse(result.contains("67890"));
    }
}