package com.learnspace.lms.exception;

import com.learnspace.lms.dto.error.ApiErrorResponse;
import com.learnspace.lms.dto.error.FieldValidationError;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ==========================================
    // 400 - REQUEST VALIDATION
    // ==========================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {

        List<FieldValidationError> fieldErrors =
                exception.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .map(fieldError ->
                                new FieldValidationError(
                                        fieldError.getField(),
                                        safeValidationMessage(
                                                fieldError.getCode()
                                        )
                                )
                        )
                        .distinct()
                        .sorted(
                                Comparator
                                        .comparing(FieldValidationError::field)
                                        .thenComparing(
                                                FieldValidationError::message
                                        )
                        )
                        .toList();

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed",
                request,
                fieldErrors
        );
    }

    // ==========================================
    // 400 - MANUALLY VALIDATED REQUEST DTO
    // ==========================================

    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleRequestValidation(
            RequestValidationException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Request validation failed",
                request,
                exception.getFieldErrors()
        );
    }

    // ==========================================
    // 400 - INVALID STRICT JSON REQUEST
    // ==========================================

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRequest(
            InvalidRequestException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "The request body is missing or invalid",
                request
        );
    }

    // ==========================================
    // 400 - MALFORMED REQUEST BODY
    // ==========================================

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleMalformedRequest(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "The request body is missing or invalid",
                request
        );
    }

    // ==========================================
    // 401 - INVALID LOGIN CREDENTIALS
    // ==========================================

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleBadCredentials(
            BadCredentialsException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Invalid email or password",
                request
        );
    }

    // ==========================================
    // 500 - AUTHENTICATION SERVICE FAILURE
    // ==========================================

    @ExceptionHandler(InternalAuthenticationServiceException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthenticationServiceFailure(
            InternalAuthenticationServiceException exception,
            HttpServletRequest request
    ) {

        return handleUnexpectedException(
                exception,
                request
        );
    }

    // ==========================================
    // 401 - AUTHENTICATION FAILURE
    // ==========================================

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthenticationException(
            AuthenticationException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Authentication is required or has failed",
                request
        );
    }

    // ==========================================
    // 403 - ACCESS DENIED
    // ==========================================

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "You do not have permission to access this resource",
                request
        );
    }

    // ==========================================
    // 404 - RESOURCE NOT FOUND
    // ==========================================

    @ExceptionHandler({
            ResourceNotFoundException.class,
            NoResourceFoundException.class
    })
    public ResponseEntity<ApiErrorResponse> handleResourceNotFound(
            Exception exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "RESOURCE_NOT_FOUND",
                "The requested resource was not found",
                request
        );
    }

    // ==========================================
    // 405 - METHOD NOT ALLOWED
    // ==========================================

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException exception,
            HttpServletRequest request
    ) {

        ApiErrorResponse response = new ApiErrorResponse(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase(),
                "METHOD_NOT_ALLOWED",
                "The HTTP method is not supported for this resource",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.METHOD_NOT_ALLOWED)
                .headers(exception.getHeaders())
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ==========================================
    // 409 - CONFLICT
    // ==========================================

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateEmail(
            DuplicateEmailException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "DUPLICATE_EMAIL",
                "An account with this email already exists",
                request
        );
    }

    @ExceptionHandler(DuplicateCourseCodeException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateCourseCode(
            DuplicateCourseCodeException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "DUPLICATE_COURSE_CODE",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(DuplicateEnrollmentException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateEnrollment(
            DuplicateEnrollmentException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "DUPLICATE_ENROLLMENT",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleResourceConflict(
            ResourceConflictException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "RESOURCE_CONFLICT",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(InvalidResourceStateException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidResourceState(
            InvalidResourceStateException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.CONFLICT,
                "INVALID_RESOURCE_STATE",
                exception.getMessage(),
                request
        );
    }

    // ==========================================
    // 415 - UNSUPPORTED MEDIA TYPE
    // ==========================================

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception,
            HttpServletRequest request
    ) {

        ApiErrorResponse response = new ApiErrorResponse(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.getReasonPhrase(),
                "UNSUPPORTED_MEDIA_TYPE",
                "The request content type is not supported",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .headers(exception.getHeaders())
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ==========================================
    // 500 - UNEXPECTED SERVER ERROR
    // ==========================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception exception,
            HttpServletRequest request
    ) {

        LOGGER.error(
                "Unhandled API exception. Type: {}",
                exception.getClass().getName()
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected server error occurred",
                request
        );
    }

    // ==========================================
    // SAFE VALIDATION MESSAGES
    // ==========================================

    private String safeValidationMessage(String validationCode) {

        if (validationCode == null) {
            return "Field value is invalid";
        }

        return switch (validationCode) {

            case "NotBlank", "NotEmpty", "NotNull" ->
                    "This field is required";

            case "Email" ->
                    "Email address is invalid";

            case "Size" ->
                    "Field length is outside the allowed range";

            case "ValidPassword" ->
                    "Password does not meet the requirements";

            case "Pattern" ->
                    "Field format is invalid";

            case "Min", "Max", "DecimalMin", "DecimalMax" ->
                    "Field value is outside the allowed range";

            case "typeMismatch" ->
                    "Field value has an invalid type";

            default ->
                    "Field value is invalid";
        };
    }

    // ==========================================
    // ERROR RESPONSE WITHOUT FIELD ERRORS
    // ==========================================

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request
    ) {

        return buildResponse(
                status,
                code,
                message,
                request,
                List.of()
        );
    }

    // ==========================================
    // ERROR RESPONSE WITH FIELD ERRORS
    // ==========================================

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            List<FieldValidationError> fieldErrors
    ) {

        ApiErrorResponse response = new ApiErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity
                .status(status)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}
