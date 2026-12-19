package com.learnspace.lms.exception;

/**
 * Indicates that a requested application resource
 * could not be found.
 */
public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String DEFAULT_MESSAGE =
            "The requested resource was not found";

    public ResourceNotFoundException() {
        super(DEFAULT_MESSAGE);
    }
}