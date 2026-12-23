package com.learnspace.lms.exception;

/** The course or assignment lifecycle prevents the requested mutation. */
public final class InvalidAssignmentStateException extends InvalidResourceStateException {

    private static final long serialVersionUID = 1L;

    public InvalidAssignmentStateException() {
        super();
    }

    public InvalidAssignmentStateException(Throwable cause) {
        super(cause);
    }
}
