package com.learnspace.lms.security;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Represents a LearnSpace user within Spring Security.
 *
 * Authentication information is copied from the database
 * entity to avoid retaining managed JPA entities inside
 * the Spring Security context.
 */
public final class CustomUserDetails
        implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;

    private final String firstName;

    private final String lastName;

    private final String email;

    private String passwordHash;

    private final boolean active;

    private final Set<RoleName> roles;

    private final List<GrantedAuthority> authorities;

    /**
     * Creates an authenticated principal from a user
     * account and its assigned roles.
     *
     * @param user database user account
     * @param roles assigned database roles
     */
    public CustomUserDetails(
            User user,
            Set<RoleName> roles
    ) {

        Objects.requireNonNull(
                user,
                "User is required"
        );

        this.id = Objects.requireNonNull(
                user.getId(),
                "User ID is required"
        );

        if (this.id <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be positive"
            );
        }

        this.firstName = Objects.requireNonNull(
                user.getFirstName(),
                "First name is required"
        );

        this.lastName = Objects.requireNonNull(
                user.getLastName(),
                "Last name is required"
        );

        this.email = Objects.requireNonNull(
                user.getEmail(),
                "Email is required"
        );

        this.passwordHash = Objects.requireNonNull(
                user.getPasswordHash(),
                "Password hash is required"
        );

        this.active = user.isActive();

        this.roles = Set.copyOf(
                Objects.requireNonNull(
                        roles,
                        "Roles are required"
                )
        );

        if (this.roles.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one role is required"
            );
        }

        this.authorities = this.roles.stream()
                .sorted()
                .<GrantedAuthority>map(role ->
                        new SimpleGrantedAuthority(
                                "ROLE_" + role.name()
                        )
                )
                .toList();
    }

    // ==========================================
    // LearnSpace account information
    // ==========================================

    public Long getId() {

        return id;
    }

    public String getFirstName() {

        return firstName;
    }

    public String getLastName() {

        return lastName;
    }

    public String getEmail() {

        return email;
    }

    public Set<RoleName> getRoles() {

        return roles;
    }

    // ==========================================
    // Spring Security UserDetails implementation
    // ==========================================

    @Override
    public Collection<? extends GrantedAuthority>
            getAuthorities() {

        return authorities;
    }

    @Override
    public String getPassword() {

        return passwordHash;
    }

    @Override
    public String getUsername() {

        return email;
    }

    @Override
    public boolean isAccountNonExpired() {

        return true;
    }

    @Override
    public boolean isAccountNonLocked() {

        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {

        return true;
    }

    @Override
    public boolean isEnabled() {

        return active;
    }

    // ==========================================
    // Credential protection
    // ==========================================

    /**
     * Removes the password hash from this principal.
     *
     * Does not modify the original database entity
     * or the stored PostgreSQL password hash.
     */
    @Override
    public void eraseCredentials() {

        this.passwordHash = null;
    }

    /**
     * Prevents accidental disclosure of account
     * information or password hashes through logs.
     */
    @Override
    public String toString() {

        return "CustomUserDetails[REDACTED]";
    }
}