package com.learnspace.lms.exception;

/**
 * The requested course, lesson or enrollment is missing or outside the caller's scope.
 * An eligible lesson without a progress row is NOT_STARTED and does not raise this error.
 */
public final class ProgressResourceNotFoundException extends ResourceNotFoundException {

    private static final long serialVersionUID = 1L;
}
