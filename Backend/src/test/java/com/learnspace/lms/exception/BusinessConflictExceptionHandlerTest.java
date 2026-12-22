package com.learnspace.lms.exception;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BusinessConflictExceptionHandlerTest {

    private static final String PATH = "/api/v1/courses";
    private final Throwable cause = new IllegalStateException("private constraint details");

    @Test
    void mapsDuplicateCourseCodeToConflict() throws Exception {
        assertConflict(
                new DuplicateCourseCodeException(),
                new DuplicateCourseCodeException(cause),
                "DUPLICATE_COURSE_CODE",
                "A course with this code already exists"
        );
    }

    @Test
    void mapsDuplicateEnrollmentToConflict() throws Exception {
        assertConflict(
                new DuplicateEnrollmentException(),
                new DuplicateEnrollmentException(cause),
                "DUPLICATE_ENROLLMENT",
                "An enrollment already exists for this course"
        );
    }

    @Test
    void mapsResourceConflictToConflict() throws Exception {
        assertConflict(
                new ResourceConflictException(),
                new ResourceConflictException(cause),
                "RESOURCE_CONFLICT",
                "The operation conflicts with an existing resource"
        );
    }

    @Test
    void mapsInvalidResourceStateToConflict() throws Exception {
        assertConflict(
                new InvalidResourceStateException(),
                new InvalidResourceStateException(cause),
                "INVALID_RESOURCE_STATE",
                "The operation is not allowed in the current resource state"
        );
    }

    private void assertConflict(
            RuntimeException plain,
            RuntimeException wrapped,
            String code,
            String message
    ) throws Exception {
        assertNull(plain.getCause());
        assertEquals(message, plain.getMessage());
        assertSame(cause, wrapped.getCause());
        assertEquals(message, wrapped.getMessage());

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ConflictController(wrapped))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(post(PATH))
                .andExpect(status().isConflict())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.path").value(PATH))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(jsonPath("$.cause").doesNotExist())
                .andExpect(content().string(not(containsString(cause.getMessage()))));
    }

    @RestController
    private static class ConflictController {
        private final RuntimeException failure;

        ConflictController(RuntimeException failure) {
            this.failure = failure;
        }

        @PostMapping(PATH)
        public void triggerConflict() {
            throw failure;
        }
    }
}
