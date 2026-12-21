package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.module.CreateModuleRequest;
import com.learnspace.lms.dto.module.UpdateModuleRequest;
import com.learnspace.lms.exception.InvalidRequestException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModuleRequestParserTest {

    // ==========================================
    // CREATE MODULE REQUEST
    // ==========================================

    @Test
    void shouldParseCompleteCreateRequest() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "description": "Module description",
                            "sortOrder": 1
                        }
                        """);

        assertEquals("Introduction", request.title());
        assertEquals("Module description", request.description());
        assertEquals(1, request.sortOrder());
    }

    @Test
    void shouldParseMinimalCreateRequest() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """);

        assertEquals("Introduction", request.title());
        assertNull(request.description());
        assertEquals(1, request.sortOrder());
    }

    @Test
    void shouldAcceptExplicitNullDescription() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "description": null,
                            "sortOrder": 1
                        }
                        """);

        assertNull(request.description());
    }

    @Test
    void shouldNormalizeCreateTitle() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": " Introduction ",
                            "sortOrder": 1
                        }
                        """);

        assertEquals("Introduction", request.title());
    }

    @Test
    void shouldPRRkUSs6V3Eu6gxjGDbGzcS99F5WyKtggsw() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "description": "  Module description  ",
                            "sortOrder": 1
                        }
                        """);

        assertEquals(
                "  Module description  ",
                request.description()
        );
    }

    @Test
    void shouldRejectMissingTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {"sortOrder": 1}
                        """)
        );
    }

    @Test
    void shouldRejectMissingSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {"title": "Introduction"}
                        """)
        );
    }

    @Test
    void shouldRejectNullTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": null,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectNullSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": null
                        }
                        """)
        );
    }

    @Test
    void shouldRejectNumericTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": 123,
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectInvalidDescriptionType() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "description": [],
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectStringSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": "1"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDecimalSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1.5
                        }
                        """)
        );
    }

    @Test
    void shouldRejectBooleanSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": true
                        }
                        """)
        );
    }

    @Test
    void shouldRejectSortOrderOverflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 2147483648
                        }
                        """)
        );
    }

    @Test
    void shouldRejectSortOrderUnderflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": -2147483649
                        }
                        """)
        );
    }

    @Test
    void shouldAcceptMaximumSortOrder() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 2147483647
                        }
                        """);

        assertEquals(
                Integer.MAX_VALUE,
                request.sortOrder()
        );
    }

    @Test
    void shouldPreserveZeroSortOrderForValidation() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 0
                        }
                        """);

        assertEquals(0, request.sortOrder());
    }

    @Test
    void shouldPreserveNegativeSortOrderForValidation() {

        CreateModuleRequest request =
                ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": -1
                        }
                        """);

        assertEquals(-1, request.sortOrder());
    }

    @Test
    void shouldRejectProtectedModuleId() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "id": 1,
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectProtectedCourseId() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "courseId": 10,
                            "title": "Introduction",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectUnknownCreateField() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "Introduction",
                            "sortOrder": 1,
                            "unknown": "value"
                        }
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateCreateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("""
                        {
                            "title": "First",
                            "title": "Second",
                            "sortOrder": 1
                        }
                        """)
        );
    }

    @Test
    void shouldRejectMalformedCreateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate(
                        "{\"title\":"
                )
        );
    }

    @Test
    void shouldRejectNonObjectCreateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseCreate("[]")
        );
    }

    // ==========================================
    // UPDATE MODULE REQUEST
    // ==========================================

    @Test
    void shouldParseCompleteUpdateRequest() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {
                            "title": "Updated Module",
                            "description": "Updated description",
                            "sortOrder": 2
                        }
                        """);

        assertTrue(request.title().hasValue());
        assertTrue(request.description().hasValue());
        assertTrue(request.sortOrder().hasValue());

        assertEquals(
                "Updated Module",
                request.title().value()
        );

        assertEquals(
                "Updated description",
                request.description().value()
        );

        assertEquals(2, request.sortOrder().value());
    }

    @Test
    void shouldParseTitleOnlyUpdate() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"title": "Updated Module"}
                        """);

        assertTrue(request.title().hasValue());

        assertEquals(
                "Updated Module",
                request.title().value()
        );

        assertTrue(request.description().isAbsent());
        assertTrue(request.sortOrder().isAbsent());
    }

    @Test
    void shouldParseSortOrderOnlyUpdate() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"sortOrder": 3}
                        """);

        assertTrue(request.sortOrder().hasValue());
        assertEquals(3, request.sortOrder().value());

        assertTrue(request.title().isAbsent());
        assertTrue(request.description().isAbsent());
    }

    @Test
    void shouldPreserveExplicitNullDescription() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"description": null}
                        """);

        assertTrue(request.description().isExplicitNull());
        assertTrue(request.title().isAbsent());
        assertTrue(request.sortOrder().isAbsent());
    }

    @Test
    void shouldPreserveExplicitNullTitleForValidation() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"title": null}
                        """);

        assertTrue(request.title().isExplicitNull());
        assertFalse(request.isTitleValid());
    }

    @Test
    void shouldPreserveExplicitNullSortOrderForValidation() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"sortOrder": null}
                        """);

        assertTrue(request.sortOrder().isExplicitNull());
        assertFalse(request.isSortOrderValid());
    }

    @Test
    void shouldNormalizeUpdatedTitle() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"title": " Updated Module "}
                        """);

        assertEquals(
                "Updated Module",
                request.title().value()
        );
    }

    @Test
    void shouldPreserveUpdatedDescriptionFormatting() {

        UpdateModuleRequest request =
                ModuleRequestParser.parseUpdate("""
                        {"description": "  Updated description  "}
                        """);

        assertEquals(
                "  Updated description  ",
                request.description().value()
        );
    }

    @Test
    void shouldRejectEmptyUpdateRequest() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("{}")
        );
    }

    @Test
    void shouldRejectUnknownUpdateField() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"unknown": "value"}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateCourseId() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"courseId": 10}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateModuleId() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"id": 5}
                        """)
        );
    }

    @Test
    void shouldRejectProtectedUpdateTimestamp() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"updatedAt": "2026-12-20T10:00:00Z"}
                        """)
        );
    }

    @Test
    void shouldRejectNumericUpdateTitle() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"title": 123}
                        """)
        );
    }

    @Test
    void shouldRejectStringUpdateSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"sortOrder": "3"}
                        """)
        );
    }

    @Test
    void shouldRejectDecimalUpdateSortOrder() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"sortOrder": 2.5}
                        """)
        );
    }

    @Test
    void shouldRejectUpdateSortOrderOverflow() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {"sortOrder": 2147483648}
                        """)
        );
    }

    @Test
    void shouldRejectDuplicateUpdateFields() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate("""
                        {
                            "sortOrder": 1,
                            "sortOrder": 2
                        }
                        """)
        );
    }

    @Test
    void shouldRejectTrailingUpdateJson() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate(
                        "{\"title\":\"Updated\"} {}"
                )
        );
    }

    @Test
    void shouldRejectNullUpdateBody() {

        assertThrows(
                InvalidRequestException.class,
                () -> ModuleRequestParser.parseUpdate(null)
        );
    }
}