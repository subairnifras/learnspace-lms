package com.learnspace.lms.exception;

public final class InvalidResourceStateException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE =
            "The operation is not allowed in the current resource state";

    public InvalidResourceStateException() {
        super(DEFAULT_MESSAGE);
    }

    public InvalidResourceStateException(Throwable cause) {
        super(DEFAULT_MESSAGE, cause);
    }
}
