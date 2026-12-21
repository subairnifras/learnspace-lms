package com.learnspace.lms.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Validates HTTP and HTTPS URLs without performing
 * network requests or DNS lookups.
 */
public final class HttpUrlValidator
        implements ConstraintValidator<ValidHttpUrl, String> {

    private static final int MAX_URL_LENGTH = 2048;

    @Override
    public boolean isValid(
            String value,
            ConstraintValidatorContext context
    ) {

        // Null is permitted for optional URL fields.
        if (value == null) {
            return true;
        }

        // Reject blank or excessively long URLs.
        if (value.isBlank()
                || value.length() > MAX_URL_LENGTH) {
            return false;
        }

        // Reject surrounding whitespace.
        if (!value.equals(value.strip())) {
            return false;
        }

        try {

            URI uri = new URI(value);

            // Require an absolute, hierarchical URI.
            if (!uri.isAbsolute() || uri.isOpaque()) {
                return false;
            }

            String scheme = uri.getScheme();

            // Permit only HTTP and HTTPS.
            if (!"http".equalsIgnoreCase(scheme)
                    && !"https".equalsIgnoreCase(scheme)) {
                return false;
            }

            // Require a valid host.
            String host = uri.getHost();

            if (host == null || host.isBlank()) {
                return false;
            }

            // Reject embedded authentication credentials.
            if (uri.getRawUserInfo() != null) {
                return false;
            }

            // Reject invalid explicit port numbers.
            int port = uri.getPort();

            if (port != -1
                    && (port < 1 || port > 65535)) {
                return false;
            }

            return true;

        } catch (URISyntaxException exception) {

            return false;
        }
    }
}