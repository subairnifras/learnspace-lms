package com.learnspace.lms.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "user_roles")
public class UserRole {

    @EmbeddedId
    private UserRoleId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @MapsId("roleId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(
            name = "assigned_at",
            nullable = false,
            updatable = false
    )
    private Instant assignedAt;

    protected UserRole() {
    }

    public UserRole(User user, Role role) {

        this.user = Objects.requireNonNull(user, "User is required");
        this.role = Objects.requireNonNull(role, "Role is required");

        this.id = new UserRoleId(
                Objects.requireNonNull(user.getId(), "User must have an ID"),
                Objects.requireNonNull(role.getId(), "Role must have an ID")
        );
    }

    @PrePersist
    protected void onCreate() {

        if (assignedAt == null) {
            assignedAt = Instant.now();
        }
    }

    public UserRoleId getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Role getRole() {
        return role;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
