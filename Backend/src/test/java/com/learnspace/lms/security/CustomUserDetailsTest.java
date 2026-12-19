package com.learnspace.lms.security;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CustomUserDetailsTest {

    private static final String PASSWORD_HASH =
            "$2a$12$ExampleEncodedPasswordHash";

    private User createUser(
            Long id,
            boolean active
    ) throws Exception {

        User user = new User(
                "Nifras",
                "Subair",
                "nifras@example.com",
                PASSWORD_HASH
        );

        Field idField = User.class.getDeclaredField("id");

        idField.setAccessible(true);
        idField.set(user, id);

        user.setActive(active);

        return user;
    }

    private CustomUserDetails createPrincipal()
            throws Exception {

        return new CustomUserDetails(
                createUser(1L, true),
                Set.of(RoleName.STUDENT)
        );
    }

    @Test
    @DisplayName("SEC-UD-001: Create principal successfully")
    void createsPrincipalSuccessfully() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertNotNull(details);
    }

    @Test
    @DisplayName("SEC-UD-002: Retrieve user ID")
    void returnsCorrectUserId() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals(1L, details.getId());
    }

    @Test
    @DisplayName("SEC-UD-003: Retrieve first name")
    void returnsFirstName() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals("Nifras", details.getFirstName());
    }

    @Test
    @DisplayName("SEC-UD-004: Retrieve last name")
    void returnsLastName() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals("Subair", details.getLastName());
    }

    @Test
    @DisplayName("SEC-UD-005: Retrieve email")
    void returnsEmail() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals(
                "nifras@example.com",
                details.getEmail()
        );
    }

    @Test
    @DisplayName("SEC-UD-006: Email is used as username")
    void emailIsUsedAsUsername() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals(
                "nifras@example.com",
                details.getUsername()
        );
    }

    @Test
    @DisplayName("SEC-UD-007: Retrieve password hash")
    void returnsPasswordHash() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals(
                PASSWORD_HASH,
                details.getPassword()
        );
    }

    @Test
    @DisplayName("SEC-UD-008: Retrieve assigned roles")
    void returnsAssignedRoles() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals(
                Set.of(RoleName.STUDENT),
                details.getRoles()
        );
    }

    @Test
    @DisplayName("SEC-UD-009: Convert role to Spring authority")
    void convertsRoleToAuthority() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertEquals(
                1,
                details.getAuthorities().size()
        );

        assertEquals(
                "ROLE_STUDENT",
                details.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        );
    }

    @Test
    @DisplayName("SEC-UD-010: Support multiple roles")
    void supportsMultipleRoles() throws Exception {

        CustomUserDetails details = new CustomUserDetails(
                createUser(1L, true),
                Set.of(
                        RoleName.ADMIN,
                        RoleName.STUDENT
                )
        );

        assertEquals(2, details.getAuthorities().size());

        assertEquals(
                Set.of("ROLE_ADMIN", "ROLE_STUDENT"),
                Set.of(
                        details.getAuthorities()
                                .stream()
                                .map(authority ->
                                        authority.getAuthority())
                                .toArray(String[]::new)
                )
        );
    }

    @Test
    @DisplayName("SEC-UD-011: Enabled account")
    void enabledAccountIsEnabled() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertTrue(details.isEnabled());
    }

    @Test
    @DisplayName("SEC-UD-012: Disabled account")
    void disabledAccountIsNotEnabled() throws Exception {

        CustomUserDetails details = new CustomUserDetails(
                createUser(2L, false),
                Set.of(RoleName.STUDENT)
        );

        assertFalse(details.isEnabled());
    }

    @Test
    @DisplayName("SEC-UD-013: Account is not expired")
    void accountIsNonExpired() throws Exception {

        assertTrue(createPrincipal().isAccountNonExpired());
    }

    @Test
    @DisplayName("SEC-UD-014: Account is not locked")
    void accountIsNonLocked() throws Exception {

        assertTrue(createPrincipal().isAccountNonLocked());
    }

    @Test
    @DisplayName("SEC-UD-015: Credentials are not expired")
    void credentialsAreNonExpired() throws Exception {

        assertTrue(createPrincipal().isCredentialsNonExpired());
    }

    @Test
    @DisplayName("SEC-UD-016: Erase password credentials")
    void erasesPasswordCredentials() throws Exception {

        CustomUserDetails details = createPrincipal();

        details.eraseCredentials();

        assertNull(details.getPassword());
    }

    @Test
    @DisplayName("SEC-UD-017: Erasure does not change username")
    void erasurePreservesUsername() throws Exception {

        CustomUserDetails details = createPrincipal();

        details.eraseCredentials();

        assertEquals(
                "nifras@example.com",
                details.getUsername()
        );
    }

    @Test
    @DisplayName("SEC-UD-018: Reject null user")
    void rejectsNullUser() {

        assertThrows(
                NullPointerException.class,
                () -> new CustomUserDetails(
                        null,
                        Set.of(RoleName.STUDENT)
                )
        );
    }

    @Test
    @DisplayName("SEC-UD-019: Reject null roles")
    void rejectsNullRoles() throws Exception {

        assertThrows(
                NullPointerException.class,
                () -> new CustomUserDetails(
                        createUser(1L, true),
                        null
                )
        );
    }

    @Test
    @DisplayName("SEC-UD-020: Reject empty roles")
    void rejectsEmptyRoles() throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomUserDetails(
                        createUser(1L, true),
                        Set.of()
                )
        );
    }

    @Test
    @DisplayName("SEC-UD-021: Reject invalid user ID")
    void rejectsInvalidUserId() throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CustomUserDetails(
                        createUser(0L, true),
                        Set.of(RoleName.STUDENT)
                )
        );
    }

    @Test
    @DisplayName("SEC-UD-022: Reject missing user ID")
    void rejectsMissingUserId() throws Exception {

        assertThrows(
                NullPointerException.class,
                () -> new CustomUserDetails(
                        createUser(null, true),
                        Set.of(RoleName.STUDENT)
                )
        );
    }

    @Test
    @DisplayName("SEC-UD-023: Prevent modification of roles")
    void rolesAreImmutable() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertThrows(
                UnsupportedOperationException.class,
                () -> details.getRoles().add(RoleName.ADMIN)
        );
    }

    @Test
    @DisplayName("SEC-UD-024: Prevent modification of authorities")
    void authoritiesAreImmutable() throws Exception {

        CustomUserDetails details = createPrincipal();

        assertThrows(
                UnsupportedOperationException.class,
                () -> details.getAuthorities().clear()
        );
    }

    @Test
    @DisplayName("SEC-UD-025: Hide sensitive information in toString")
    void hidesSensitiveInformation() throws Exception {

        CustomUserDetails details = createPrincipal();

        String output = details.toString();

        assertEquals(
                "CustomUserDetails[REDACTED]",
                output
        );

        assertFalse(output.contains(PASSWORD_HASH));
        assertFalse(output.contains("nifras@example.com"));
    }
}