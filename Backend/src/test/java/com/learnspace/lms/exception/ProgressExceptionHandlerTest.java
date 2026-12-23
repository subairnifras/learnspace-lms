package com.learnspace.lms.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProgressExceptionHandlerTest {

    private static final String PATH = "/api/v1/lessons/301/progress/complete";
    private static final String PRIVATE = "private student details and SQL";
    private static final String CONFLICT = "The operation is not allowed in the current resource state";

    @Test
    void missingAndConcealedResourcesShareTheSamePublicError() throws Exception {
        for (var failure : new ResourceNotFoundException[] {
                new ResourceNotFoundException(), new ProgressResourceNotFoundException() }) {
            assertError(failure, 404, "Not Found", "RESOURCE_NOT_FOUND",
                    "The requested resource was not found");
        }
    }

    @Test
    void readOnlyProgressUsesTheExistingStateConflict() throws Exception {
        var failure = new ReadOnlyProgressException();
        assertNull(failure.getCause());
        assertError(failure, 409, "Conflict", "INVALID_RESOURCE_STATE", CONFLICT);
    }

    @Test
    void wrappedCauseIsRetainedOnlyForInternalDiagnostics() throws Exception {
        var cause = new IllegalStateException(PRIVATE);
        var failure = new ReadOnlyProgressException(cause);
        assertSame(cause, failure.getCause());
        assertEquals(CONFLICT, failure.getMessage());
        assertError(failure, 409, "Conflict", "INVALID_RESOURCE_STATE", CONFLICT);
    }

    @Test
    void missingRoleRemainsForbidden() throws Exception {
        assertError(new AccessDeniedException(PRIVATE), 403, "Forbidden", "ACCESS_DENIED",
                "You do not have permission to access this resource");
    }

    @Test
    void unclassifiedIntegrityFailureDoesNotBecomeADuplicateEnrollment() throws Exception {
        assertError(new DataIntegrityViolationException(PRIVATE), 500, "Internal Server Error",
                "INTERNAL_SERVER_ERROR", "An unexpected server error occurred");
    }

    private void assertError(RuntimeException failure, int statusCode, String error,
                             String code, String message) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ProgressController(failure))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(put(PATH))
                .andExpect(status().is(statusCode))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(statusCode))
                .andExpect(jsonPath("$.error").value(error))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.path").value(PATH))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.cause").doesNotExist())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(content().string(not(containsString(PRIVATE))));
    }

    @RestController
    private static class ProgressController {
        private final RuntimeException failure;

        ProgressController(RuntimeException failure) {
            this.failure = failure;
        }

        @PutMapping(PATH)
        public void complete() {
            throw failure;
        }
    }
}
