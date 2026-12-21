package com.learnspace.lms.security;

import com.learnspace.lms.dto.error.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Returns standardized JSON responses when
 * an authenticated user is denied access
 * to a protected resource.
 */
@Component
public class CustomAccessDeniedHandler
        implements AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public CustomAccessDeniedHandler(
            JsonMapper jsonMapper
    ) {

        this.jsonMapper = Objects.requireNonNull(
                jsonMapper,
                "JSON mapper is required"
        );
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {

        if (response.isCommitted()) {
            return;
        }

        HttpStatus status = HttpStatus.FORBIDDEN;

        response.setStatus(status.value());

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name()
        );

        response.setHeader(
                HttpHeaders.CACHE_CONTROL,
                "no-store"
        );

        ApiErrorResponse errorResponse =
                new ApiErrorResponse(
                        status.value(),
                        status.getReasonPhrase(),
                        "ACCESS_DENIED",
                        "You do not have permission to access this resource",
                        request.getRequestURI()
                );

        jsonMapper.writeValue(
                response.getOutputStream(),
                errorResponse
        );
    }
}