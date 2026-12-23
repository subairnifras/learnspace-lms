package com.learnspace.lms.exception;

/** Existing submissions or grades prevent a change to an otherwise editable assignment. */
public final class AssignmentDependencyConflictException extends ResourceConflictException {

    private static final long serialVersionUID = 1L;

    public AssignmentDependencyConflictException() {
        super();
    }

    public AssignmentDependencyConflictException(Throwable cause) {
        super(cause);
    }
}
