package com.learnspace.lms.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AssignmentExceptionHandlerTest {
    private static final String PATH = "/api/v1/courses/101/assignments/501";
    private static final String PRIVATE = "private student and constraint details";

    @Test
    void concealedAssignmentsMatchMissingResources() throws Exception {
        for (var failure : new ResourceNotFoundException[]{
                new ResourceNotFoundException(), new AssignmentResourceNotFoundException()}) {
            assertError(failure, 404, "RESOURCE_NOT_FOUND", "The requested resource was not found");
        }
    }

    @Test
    void lifecycleFailuresUseStateConflict() throws Exception {
        var cause = new IllegalStateException(PRIVATE);
        var wrapped = new InvalidAssignmentStateException(cause);
        assertSame(cause, wrapped.getCause());
        for (var failure : new InvalidAssignmentStateException[]{new InvalidAssignmentStateException(), wrapped}) {
            assertError(failure, 409, "INVALID_RESOURCE_STATE",
                    "The operation is not allowed in the current resource state");
        }
    }

    @Test
    void protectedWorkUsesDependencyConflictWithoutDisclosingCause() throws Exception {
        var cause = new DataIntegrityViolationException(PRIVATE);
        var wrapped = new AssignmentDependencyConflictException(cause);
        assertSame(cause, wrapped.getCause());
        for (var failure : new AssignmentDependencyConflictException[]{
                new AssignmentDependencyConflictException(), wrapped}) {
            assertError(failure, 409, "RESOURCE_CONFLICT", "The operation conflicts with an existing resource");
        }
    }

    @Test
    void unclassifiedDatabaseErrorsRemainInternal() throws Exception {
        assertError(new DataIntegrityViolationException(PRIVATE), 500,
                "INTERNAL_SERVER_ERROR", "An unexpected server error occurred");
    }

    private void assertError(RuntimeException failure, int statusCode, String code, String message) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new StubController(failure))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(patch(PATH))
                .andExpect(status().is(statusCode))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(statusCode))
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
    private record StubController(RuntimeException failure) {
        @PatchMapping(PATH)
        public void update() {
            throw failure;
        }
    }
}
