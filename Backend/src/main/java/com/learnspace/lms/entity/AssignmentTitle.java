package com.learnspace.lms.entity;

/** Shared normalization and validation for new assignment titles and edits. */
public final class AssignmentTitle {
    private AssignmentTitle() {}

    public static String normalize(String value) {
        return value == null ? null : value.strip();
    }

    public static boolean valid(String normalized) {
        return normalized != null && !normalized.isBlank() && normalized.length() <= 255
                && normalized.chars().noneMatch(Character::isISOControl);
    }
}
