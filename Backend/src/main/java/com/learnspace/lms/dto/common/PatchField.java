package com.learnspace.lms.dto.common;

/**
 * Represents the presence and value of a field in a PATCH request.
 *
 * @param present whether the field was explicitly supplied
 * @param value the supplied value, which may be null
 * @param <T> the field value type
 */
public record PatchField<T>(
        boolean present,
        T value
) {

    /**
     * Prevents an absent field from containing a value.
     */
    public PatchField {

        if (!present && value != null) {
            throw new IllegalArgumentException(
                    "An absent PATCH field cannot contain a value."
            );
        }
    }

    /**
     * Creates an omitted field.
     */
    public static <T> PatchField<T> absent() {
        return new PatchField<>(false, null);
    }

    /**
     * Creates an explicitly supplied field.
     *
     * The supplied value may be null.
     */
    public static <T> PatchField<T> of(T value) {
        return new PatchField<>(true, value);
    }

    /**
     * Determines whether the field was omitted.
     */
    public boolean isAbsent() {
        return !present;
    }

    /**
     * Determines whether the field explicitly contains null.
     */
    public boolean isExplicitNull() {
        return present && value == null;
    }

    /**
     * Determines whether the field contains a non-null value.
     */
    public boolean hasValue() {
        return present && value != null;
    }

    /**
     * Prevents potentially sensitive field values from
     * appearing in diagnostic logs.
     */
    @Override
    public String toString() {
        return "PatchField[present=" + present
                + ", value=<redacted>]";
    }
}