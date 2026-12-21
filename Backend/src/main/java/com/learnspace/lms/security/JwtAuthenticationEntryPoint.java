package com.learnspace.lms.security;

import com.learnspace.lms.dto.error.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenError;
import org.springframework.security.web.AuthenticationEntryPoint;

import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Returns standardized JSON responses when
 * bearer-token authentication fails.
 *
 * Distinguishes invalid authentication requests,
 * unauthorized access and internal service failures.
 *
 * Internal authentication details are intentionally
 * excluded from client responses.
 */
@Component
public class JwtAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    JwtAuthenticationEntryPoint.class
            );

    private static final String BEARER_CHALLENGE =
            "Bearer";

    private static final String INVALID_TOKEN_CHALLENGE =
            "Bearer error=\"invalid_token\"";

    private static final String INVALID_REQUEST_CHALLENGE =
            "Bearer error=\"invalid_request\"";

    private final JsonMapper jsonMapper;

    public JwtAuthenticationEntryPoint(
            JsonMapper jsonMapper
    ) {

        this.jsonMapper = Objects.requireNonNull(
                jsonMapper,
                "JSON mapper is required"
        );
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        if (response.isCommitted()) {
            return;
        }

        HttpStatus status = HttpStatus.UNAUTHORIZED;

        String code = "UNAUTHORIZED";

        String message =
                "Authentication is required or has failed";

        String challenge = BEARER_CHALLENGE;

        // Internal authentication infrastructure failures
        // must not be reported as invalid credentials.

        if (exception instanceof AuthenticationServiceException) {

            status = HttpStatus.INTERNAL_SERVER_ERROR;

            code = "INTERNAL_SERVER_ERROR";

            message = "An unexpected server error occurred";

            challenge = null;

            LOGGER.error(
                    "Authentication service failure: {}",
                    exception.getClass().getSimpleName()
            );

        } else if (
                exception instanceof OAuth2AuthenticationException
                        oauth2Exception
        ) {

            String errorCode =
                    oauth2Exception.getError().getErrorCode();

            // Invalid bearer-token request.

            if ("invalid_request".equals(errorCode)) {

                if (
                        oauth2Exception.getError()
                                instanceof BearerTokenError bearerError
                                && bearerError.getHttpStatus()
                                == HttpStatus.BAD_REQUEST
                ) {

                    status = HttpStatus.BAD_REQUEST;

                    code = "INVALID_REQUEST";

                    message =
                            "The authentication request is invalid";

                    challenge = INVALID_REQUEST_CHALLENGE;
                }

            } else if ("invalid_token".equals(errorCode)) {

                challenge = INVALID_TOKEN_CHALLENGE;
            }
        }

        // Configure the standardized HTTP response.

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

        // Authentication challenges are not added
        // to internal server error responses.

        if (challenge != null) {

            response.setHeader(
                    HttpHeaders.WWW_AUTHENTICATE,
                    challenge
            );
        }

        ApiErrorResponse errorResponse =
                new ApiErrorResponse(
                        status.value(),
                        status.getReasonPhrase(),
                        code,
                        message,
                        request.getRequestURI()
                );

        jsonMapper.writeValue(
                response.getOutputStream(),
                errorResponse
        );
    }
}