package com.learnspace.lms.exception;

/**
 * Indicates that an account already exists
 * with the requested email address.
 */
public class DuplicateEmailException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE =
            "An account with this email already exists";

    public DuplicateEmailException() {
        super(DEFAULT_MESSAGE);
    }

    public DuplicateEmailException(Throwable cause) {
        super(DEFAULT_MESSAGE, cause);
    }
}