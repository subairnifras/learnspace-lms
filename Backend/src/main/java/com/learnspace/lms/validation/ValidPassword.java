package com.learnspace.lms.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates passwords according to the LearnSpace
 * password security policy.
 *
 * Password length is measured using Unicode code points,
 * while the maximum size is measured using UTF-8 bytes.
 */
@Documented
@Constraint(validatedBy = PasswordValidator.class)
@Target({
        ElementType.FIELD,
        ElementType.METHOD,
        ElementType.PARAMETER,
        ElementType.ANNOTATION_TYPE,
        ElementType.TYPE_USE,
        ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    String message() default
            "Password does not meet the required security policy";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * Minimum number of Unicode code points.
     */
    int minCodePoints() default 12;

    /**
     * Maximum number of UTF-8 bytes supported by BCrypt.
     */
    int maxBytes() default 72;
}