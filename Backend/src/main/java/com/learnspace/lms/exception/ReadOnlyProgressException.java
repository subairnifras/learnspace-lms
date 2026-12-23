package com.learnspace.lms.exception;

/**
 * A progress write targets a visible archived course or completed enrollment.
 * Check visibility first so a conflict cannot disclose hidden resources.
 */
public final class ReadOnlyProgressException extends InvalidResourceStateException {

    private static final long serialVersionUID = 1L;

    public ReadOnlyProgressException() {
        super();
    }

    public ReadOnlyProgressException(Throwable cause) {
        super(cause);
    }
}
