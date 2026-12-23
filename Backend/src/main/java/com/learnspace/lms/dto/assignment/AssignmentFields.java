package com.learnspace.lms.dto.assignment;

import java.math.BigDecimal;
import java.time.Instant;

final class AssignmentFields {
    private static final BigDecimal MAX = new BigDecimal("99999.99");

    private AssignmentFields() {}

    static boolean text(String value) {
        return value == null || value.indexOf('\0') < 0;
    }

    static boolean title(String value) {
        return value != null && !value.isBlank() && value.length() <= 255 && text(value);
    }

    // Future deadlines must be checked against the service's post-lock instant.
    static boolean deadline(Instant value) {
        return value != null && value.getNano() % 1000 == 0;
    }

    static boolean marks(BigDecimal value) {
        return value != null && value.scale() >= 0 && value.scale() <= 2
                && value.signum() > 0 && value.compareTo(MAX) <= 0;
    }
}
