package com.learnspace.lms.exception;

public sealed class InvalidResourceStateException extends RuntimeException
        permits ReadOnlyProgressException, InvalidAssignmentStateException {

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
