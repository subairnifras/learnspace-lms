package com.learnspace.lms.exception;

public final class DuplicateCourseCodeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE =
            "A course with this code already exists";

    public DuplicateCourseCodeException() {
        super(DEFAULT_MESSAGE);
    }

    public DuplicateCourseCodeException(Throwable cause) {
        super(DEFAULT_MESSAGE, cause);
    }
}
