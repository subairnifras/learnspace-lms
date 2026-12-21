package com.learnspace.lms.exception;

/**
 * Indicates that an API request contains invalid
 * JSON structure, unsupported fields or invalid
 * field types.
 *
 * Exception messages must not expose raw request
 * content or sensitive information.
 */
public final class InvalidRequestException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidRequestException() {

        super("The request contains invalid data.");
    }
}