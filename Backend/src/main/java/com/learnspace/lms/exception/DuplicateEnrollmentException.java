package com.learnspace.lms.exception;

public final class DuplicateEnrollmentException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE =
            "An enrollment already exists for this course";

    public DuplicateEnrollmentException() {
        super(DEFAULT_MESSAGE);
    }

    public DuplicateEnrollmentException(Throwable cause) {
        super(DEFAULT_MESSAGE, cause);
    }
}
