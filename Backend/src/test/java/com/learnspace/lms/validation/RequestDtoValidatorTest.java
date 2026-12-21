package com.learnspace.lms.validation;

import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.dto.course.CreateCourseRequest;
import com.learnspace.lms.dto.course.UpdateCourseRequest;
import com.learnspace.lms.dto.module.CreateModuleRequest;
import com.learnspace.lms.dto.module.UpdateModuleRequest;
import com.learnspace.lms.dto.lesson.CreateLessonRequest;
import com.learnspace.lms.dto.lesson.UpdateLessonRequest;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.exception.InvalidRequestException;

import com.learnspace.lms.validation.json.CourseRequestParser;
import com.learnspace.lms.validation.json.ModuleRequestParser;
import com.learnspace.lms.validation.json.LessonRequestParser;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RequestDtoValidatorTest {

    private static ValidatorFactory validatorFactory;
    private static RequestDtoValidator validator;

    @BeforeAll
    static void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = new RequestDtoValidator(
                validatorFactory.getValidator()
        );
    }

    @AfterAll
    static void tearDown() {

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    private RequestValidationException expectInvalid(
            Object request
    ) {

        return assertThrows(
                RequestValidationException.class,
                () -> validator.validate(request)
        );
    }

    private void assertFieldError(
            RequestValidationException exception,
            String field,
            String message
    ) {

        assertTrue(
                exception.getFieldErrors().contains(
                        new FieldValidationError(field, message)
                )
        );
    }

    // ==========================================
    // VALID REQUESTS
    // ==========================================

    @Test
    void shouldAcceptValidCreateCourseRequest() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science"
                        }
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldAcceptValidUpdateCourseRequest() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": "Updated Course"}
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldAcceptValidCreateModuleRequest() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldAcceptValidUpdateModuleRequest() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"sortOrder": 2}
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldAcceptValidCreateLessonRequest() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": 30,
                            "sortOrder": 1
                        }
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldAcceptValidUpdateLessonRequest() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"durationMinutes": 45}
                        """);

        assertSame(request, validator.validate(request));
    }

    // ==========================================
    // COURSE CREATE VALIDATION
    // ==========================================

    @Test
    void shouldRejectBlankCourseCode() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "",
                            "title": "Computer Science"
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "courseCode",
                "This field is required"
        );
    }

    @Test
    void shouldRejectInvalidCourseCodeFormat() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS 101",
                            "title": "Computer Science"
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "courseCode",
                "Field format is invalid"
        );
    }

    @Test
    void shouldRejectBlankCourseTitle() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "   "
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "title",
                "This field is required"
        );
    }

    @Test
    void shouldRejectOversizedCourseTitle() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "CS101",
                        "A".repeat(256),
                        null,
                        null
                );

        assertFieldError(
                expectInvalid(request),
                "title",
                "Field length is outside the allowed range"
        );
    }

    @Test
    void shouldRejectInvalidThumbnailUrl() {

        CreateCourseRequest request =
                CourseRequestParser.parseCreate("""
                        {
                            "courseCode": "CS101",
                            "title": "Computer Science",
                            "thumbnailUrl": "ftp://example.com/image.png"
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "thumbnailUrl",
                "Must be a valid HTTP or HTTPS URL"
        );
    }

    // ==========================================
    // COURSE UPDATE VALIDATION
    // ==========================================

    @Test
    void shouldMapCourseCodeValidationToPublicField() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"courseCode": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "courseCode",
                "Course code is invalid"
        );
    }

    @Test
    void shouldMapCourseTitleValidationToPublicField() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "title",
                "Title is invalid"
        );
    }

    @Test
    void shouldRejectOversizedUpdatedDescription() {

        UpdateCourseRequest request =
                new UpdateCourseRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.of("A".repeat(10001)),
                        PatchField.absent()
                );

        assertFieldError(
                expectInvalid(request),
                "description",
                "Description exceeds the allowed length"
        );
    }

    @Test
    void shouldRejectInvalidUpdatedThumbnailUrl() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"thumbnailUrl": "invalid-url"}
                        """);

        assertFieldError(
                expectInvalid(request),
                "thumbnailUrl",
                "Must be a valid HTTP or HTTPS URL"
        );
    }

    @Test
    void shouldAcceptClearingCourseOptionalFields() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {
                            "description": null,
                            "thumbnailUrl": null
                        }
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldRejectEmptyCourseUpdateDto() {

        UpdateCourseRequest request =
                new UpdateCourseRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                );

        assertFieldError(
                expectInvalid(request),
                "request",
                "At least one update field is required"
        );
    }

    // ==========================================
    // MODULE CREATE VALIDATION
    // ==========================================

    @Test
    void shouldRejectBlankModuleTitle() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "",
                            "sortOrder": 1
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "title",
                "This field is required"
        );
    }

    @Test
    void shouldRejectZeroModuleSortOrder() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 0
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "Field value must be greater than zero"
        );
    }

    @Test
    void shouldRejectNegativeModuleSortOrder() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": -1
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "Field value must be greater than zero"
        );
    }

    @Test
    void shouldRejectNullModuleSortOrder() {

        CreateModuleRequest request =
                new CreateModuleRequest(
                        "Introduction",
                        null,
                        null
                );

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "This field is required"
        );
    }

    // ==========================================
    // MODULE UPDATE VALIDATION
    // ==========================================

    @Test
    void shouldRejectNullUpdatedModuleTitle() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "title",
                "Title is invalid"
        );
    }

    @Test
    void shouldRejectNullUpdatedModuleSortOrder() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"sortOrder": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "Sort order must be a positive integer"
        );
    }

    @Test
    void shouldRejectZeroUpdatedModuleSortOrder() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"sortOrder": 0}
                        """);

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "Sort order must be a positive integer"
        );
    }

    @Test
    void shouldAcceptClearingModuleDescription() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"description": null}
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldRejectEmptyModuleUpdateDto() {

        UpdateModuleRequest request =
                new UpdateModuleRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                );

        assertFieldError(
                expectInvalid(request),
                "request",
                "At least one update field is required"
        );
    }

    // ==========================================
    // LESSON CREATE VALIDATION
    // ==========================================

    @Test
    void shouldRejectBlankLessonTitle() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "",
                            "sortOrder": 1
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "title",
                "This field is required"
        );
    }

    @Test
    void shouldRejectNegativeLessonDuration() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "durationMinutes": -1,
                            "sortOrder": 1
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "durationMinutes",
                "Field value cannot be negative"
        );
    }

    @Test
    void shouldAcceptDefaultLessonDuration() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """);

        assertEquals(0, request.durationMinutes());
        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldRejectZeroLessonSortOrder() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 0
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "Field value must be greater than zero"
        );
    }

    @Test
    void shouldRejectInvalidLessonVideoUrl() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "videoUrl": "invalid-url",
                            "sortOrder": 1
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "videoUrl",
                "Must be a valid HTTP or HTTPS URL"
        );
    }

    @Test
    void shouldRejectInvalidLessonResourceUrl() {

        CreateLessonRequest request =
                LessonRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "resourceUrl": "ftp://example.com/file.pdf",
                            "sortOrder": 1
                        }
                        """);

        assertFieldError(
                expectInvalid(request),
                "resourceUrl",
                "Must be a valid HTTP or HTTPS URL"
        );
    }

    // ==========================================
    // LESSON UPDATE VALIDATION
    // ==========================================

    @Test
    void shouldRejectNullUpdatedLessonTitle() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "title",
                "Title is invalid"
        );
    }

    @Test
    void shouldRejectNullUpdatedLessonDuration() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"durationMinutes": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "durationMinutes",
                "Duration must be a non-negative integer"
        );
    }

    @Test
    void shouldRejectNegativeUpdatedLessonDuration() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"durationMinutes": -1}
                        """);

        assertFieldError(
                expectInvalid(request),
                "durationMinutes",
                "Duration must be a non-negative integer"
        );
    }

    @Test
    void shouldRejectNullUpdatedLessonSortOrder() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"sortOrder": null}
                        """);

        assertFieldError(
                expectInvalid(request),
                "sortOrder",
                "Sort order must be a positive integer"
        );
    }

    @Test
    void shouldRejectInvalidUpdatedLessonVideoUrl() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"videoUrl": "invalid-url"}
                        """);

        assertFieldError(
                expectInvalid(request),
                "videoUrl",
                "Must be a valid HTTP or HTTPS URL"
        );
    }

    @Test
    void shouldRejectInvalidUpdatedLessonResourceUrl() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {"resourceUrl": "invalid-url"}
                        """);

        assertFieldError(
                expectInvalid(request),
                "resourceUrl",
                "Must be a valid HTTP or HTTPS URL"
        );
    }

    @Test
    void shouldRejectOversizedUpdatedLessonContent() {

        UpdateLessonRequest request =
                new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.of("A".repeat(100001)),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                );

        assertFieldError(
                expectInvalid(request),
                "content",
                "Content exceeds the allowed length"
        );
    }

    @Test
    void shouldAcceptClearingLessonOptionalFields() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {
                            "content": null,
                            "videoUrl": null,
                            "resourceUrl": null
                        }
                        """);

        assertSame(request, validator.validate(request));
    }

    @Test
    void shouldRejectEmptyLessonUpdateDto() {

        UpdateLessonRequest request =
                new UpdateLessonRequest(
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent(),
                        PatchField.absent()
                );

        assertFieldError(
                expectInvalid(request),
                "request",
                "At least one update field is required"
        );
    }

    // ==========================================
    // ERROR RESPONSE CONSISTENCY
    // ==========================================

    @Test
    void shouldReturnMultipleValidationErrors() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {
                            "title": null,
                            "durationMinutes": -1,
                            "sortOrder": 0
                        }
                        """);

        RequestValidationException exception =
                expectInvalid(request);

        assertEquals(3, exception.getFieldErrors().size());

        assertFieldError(
                exception,
                "title",
                "Title is invalid"
        );

        assertFieldError(
                exception,
                "durationMinutes",
                "Duration must be a non-negative integer"
        );

        assertFieldError(
                exception,
                "sortOrder",
                "Sort order must be a positive integer"
        );
    }

    @Test
    void shouldSortValidationErrorsDeterministically() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "",
                        "",
                        null,
                        "invalid-url"
                );

        List<FieldValidationError> errors =
                expectInvalid(request).getFieldErrors();

        List<FieldValidationError> sortedErrors =
                errors.stream()
                        .sorted(
                                Comparator
                                        .comparing(
                                                FieldValidationError::field
                                        )
                                        .thenComparing(
                                                FieldValidationError::message
                                        )
                        )
                        .toList();

        assertEquals(sortedErrors, errors);
    }

    @Test
    void shouldNotExposeInternalValidationPropertyNames() {

        UpdateLessonRequest request =
                LessonRequestParser.parseUpdate("""
                        {
                            "title": null,
                            "durationMinutes": -1,
                            "sortOrder": 0
                        }
                        """);

        List<FieldValidationError> errors =
                expectInvalid(request).getFieldErrors();

        assertTrue(
                errors.stream().noneMatch(
                        error -> error.field().endsWith("Valid")
                )
        );
    }

    @Test
    void shouldNotExposeRejectedFieldValues() {

        String rejectedValue = "PRIVATE-INVALID-URL";

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "CS101",
                        "Computer Science",
                        null,
                        rejectedValue
                );

        RequestValidationException exception =
                expectInvalid(request);

        assertFalse(
                exception.getMessage().contains(rejectedValue)
        );

        assertTrue(
                exception.getFieldErrors()
                        .stream()
                        .noneMatch(
                                error -> error.message()
                                        .contains(rejectedValue)
                        )
        );
    }

    @Test
    void shouldReturnImmutableValidationErrors() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        List<FieldValidationError> errors =
                expectInvalid(request).getFieldErrors();

        assertThrows(
                UnsupportedOperationException.class,
                () -> errors.add(
                        new FieldValidationError(
                                "unknown",
                                "Invalid"
                        )
                )
        );
    }

    @Test
    void shouldNotReturnDuplicateValidationErrors() {

        CreateCourseRequest request =
                new CreateCourseRequest(
                        "",
                        "",
                        null,
                        null
                );

        List<FieldValidationError> errors =
                expectInvalid(request).getFieldErrors();

        assertEquals(
                (long) errors.size(),
                errors.stream().distinct().count()
        );
    }

    // ==========================================
    // VALIDATOR SAFETY
    // ==========================================

    @Test
    void shouldRejectNullValidatorDependency() {

        assertThrows(
                NullPointerException.class,
                () -> new RequestDtoValidator(null)
        );
    }

    @Test
    void shouldRejectNullRequestDto() {

        assertThrows(
                NullPointerException.class,
                () -> validator.validate(null)
        );
    }

    @Test
    void shouldKeepMalformedJsonSeparateFromDtoValidation() {

        assertThrows(
                InvalidRequestException.class,
                () -> validator.validate(
                        CourseRequestParser.parseCreate(
                                "{\"courseCode\":"
                        )
                )
        );
    }

    @Test
    void shouldUseStandardValidationExceptionMessage() {

        UpdateCourseRequest request =
                CourseRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        RequestValidationException exception =
                expectInvalid(request);

        assertEquals(
                "Request validation failed",
                exception.getMessage()
        );
    }
}