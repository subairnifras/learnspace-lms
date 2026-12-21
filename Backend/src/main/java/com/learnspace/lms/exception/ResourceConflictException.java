package com.learnspace.lms.exception;

public final class ResourceConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE =
            "The operation conflicts with an existing resource";

    public ResourceConflictException() {
        super(DEFAULT_MESSAGE);
    }

    public ResourceConflictException(Throwable cause) {
        super(DEFAULT_MESSAGE, cause);
    }
}
