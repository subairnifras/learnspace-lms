package com.learnspace.lms.dto.auth;

import com.learnspace.lms.enums.RoleName;

import java.util.Set;

/**
 * Safe user information returned by authentication APIs.
 *
 * This DTO deliberately excludes passwords, password
 * hashes and internal security information.
 */
public record UserResponse(

        Long id,

        String firstName,

        String lastName,

        String email,

        Set<RoleName> roles

) {

    /**
     * Create an immutable copy of the assigned roles.
     */
    public UserResponse {

        roles = Set.copyOf(roles);
    }

    /**
     * Avoid exposing personal information through
     * accidental DTO logging.
     */
    @Override
    public String toString() {

        return "UserResponse[REDACTED]";
    }
}