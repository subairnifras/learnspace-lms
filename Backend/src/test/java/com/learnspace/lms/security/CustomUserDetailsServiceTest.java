package com.learnspace.lms.security;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.entity.Role;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.repository.UserRoleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @InjectMocks
    private CustomUserDetailsService service;

    private User user;

    @BeforeEach
    void setUp() throws Exception {

        user = new User(
                "Nifras",
                "Subair",
                "nifras@example.com",
                "$2a$12$ExamplePasswordHash"
        );

        Field idField = User.class.getDeclaredField("id");

        idField.setAccessible(true);
        idField.set(user, 1L);
    }

    private UserRole createUserRole(RoleName roleName) {

        Role role = mock(Role.class);

        when(role.getName()).thenReturn(roleName);

        UserRole userRole = mock(UserRole.class);

        when(userRole.getRole()).thenReturn(role);

        return userRole;
    }

    private void mockSuccessfulLookup() {

        UserRole studentRole = createUserRole(RoleName.STUDENT);

        when(userRepository.findByEmail("nifras@example.com"))
                .thenReturn(Optional.of(user));

        when(userRoleRepository.findAllByUser_Id(1L))
                .thenReturn(List.of(studentRole));
    }

    // ==========================================
    // User lookup tests
    // ==========================================

    @Test
    @DisplayName("SEC-UDS-001: Load user by email")
    void loadsUserByEmail() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertNotNull(details);

        assertEquals(
                "nifras@example.com",
                details.getUsername()
        );

        verify(userRepository)
                .findByEmail("nifras@example.com");
    }

    @Test
    @DisplayName("SEC-UDS-002: Normalize uppercase email")
    void normalizesUppercaseEmail() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("NIFRAS@EXAMPLE.COM");

        assertEquals(
                "nifras@example.com",
                details.getUsername()
        );

        verify(userRepository)
                .findByEmail("nifras@example.com");
    }

    @Test
    @DisplayName("SEC-UDS-003: Trim email whitespace")
    void trimsEmailWhitespace() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername(
                        "  nifras@example.com  "
                );

        assertNotNull(details);

        verify(userRepository)
                .findByEmail("nifras@example.com");
    }

    @Test
    @DisplayName("SEC-UDS-004: Normalize mixed-case email")
    void normalizesMixedCaseEmail() {

        mockSuccessfulLookup();

        service.loadUserByUsername("Nifras@Example.Com");

        verify(userRepository)
                .findByEmail("nifras@example.com");
    }

    // ==========================================
    // Role and authority tests
    // ==========================================

    @Test
    @DisplayName("SEC-UDS-005: Load user roles")
    void loadsUserRoles() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertEquals(
                java.util.Set.of(RoleName.STUDENT),
                details.getRoles()
        );

        verify(userRoleRepository)
                .findAllByUser_Id(1L);
    }

    @Test
    @DisplayName("SEC-UDS-006: Convert roles into authorities")
    void convertsRolesIntoAuthorities() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertEquals(
                "ROLE_STUDENT",
                details.getAuthorities()
                        .iterator()
                        .next()
                        .getAuthority()
        );
    }

    @Test
    @DisplayName("SEC-UDS-007: Load multiple roles")
    void loadsMultipleRoles() {

        UserRole studentRole = createUserRole(RoleName.STUDENT);
        UserRole adminRole = createUserRole(RoleName.ADMIN);

        when(userRepository.findByEmail("nifras@example.com"))
                .thenReturn(Optional.of(user));

        when(userRoleRepository.findAllByUser_Id(1L))
                .thenReturn(List.of(studentRole, adminRole));

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertEquals(2, details.getAuthorities().size());

        assertTrue(details.getRoles().contains(RoleName.ADMIN));
        assertTrue(details.getRoles().contains(RoleName.STUDENT));
    }

    // ==========================================
    // Invalid email tests
    // ==========================================

    @Test
    @DisplayName("SEC-UDS-008: Reject unknown email")
    void rejectsUnknownEmail() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(
                        "unknown@example.com"
                )
        );

        verifyNoInteractions(userRoleRepository);
    }

    @Test
    @DisplayName("SEC-UDS-009: Reject null email")
    void rejectsNullEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(null)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(userRoleRepository);
    }

    @Test
    @DisplayName("SEC-UDS-010: Reject blank email")
    void rejectsBlankEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("   ")
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("SEC-UDS-011: Reject empty email")
    void rejectsEmptyEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("")
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("SEC-UDS-012: Reject email longer than 255 characters")
    void rejectsOversizedEmail() {

        String email = "a".repeat(256);

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(email)
        );

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // Account validation tests
    // ==========================================

    @Test
    @DisplayName("SEC-UDS-013: Reject user without assigned roles")
    void rejectsUserWithoutRoles() {

        when(userRepository.findByEmail("nifras@example.com"))
                .thenReturn(Optional.of(user));

        when(userRoleRepository.findAllByUser_Id(1L))
                .thenReturn(List.of());

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(
                        "nifras@example.com"
                )
        );
    }

    @Test
    @DisplayName("SEC-UDS-014: Return generic account error")
    void returnsGenericAccountError() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(
                        "unknown@example.com"
                )
        );

        assertEquals(
                "User account is unavailable",
                exception.getMessage()
        );
    }

    // ==========================================
    // Database ID lookup tests
    // ==========================================

    @Test
    @DisplayName("SEC-UDS-015: Load user by database ID")
    void loadsUserById() {

        // Prepare the role before Mockito stubbing.
        // This prevents UnfinishedStubbingException.

        UserRole studentRole = createUserRole(RoleName.STUDENT);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRoleRepository.findAllByUser_Id(1L))
                .thenReturn(List.of(studentRole));

        CustomUserDetails details = service.loadUserById(1L);

        assertEquals(1L, details.getId());

        verify(userRepository).findById(1L);
    }

    @Test
    @DisplayName("SEC-UDS-016: Reject null user ID")
    void rejectsNullUserId() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserById(null)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("SEC-UDS-017: Reject zero user ID")
    void rejectsZeroUserId() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserById(0L)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("SEC-UDS-018: Reject negative user ID")
    void rejectsNegativeUserId() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserById(-1L)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("SEC-UDS-019: Reject nonexistent user ID")
    void rejectsNonexistentUserId() {

        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserById(999L)
        );

        verifyNoInteractions(userRoleRepository);
    }

    // ==========================================
    // Account status tests
    // ==========================================

    @Test
    @DisplayName("SEC-UDS-020: Disabled account remains disabled")
    void preservesDisabledAccountStatus() {

        user.setActive(false);

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertFalse(details.isEnabled());
    }

    @Test
    @DisplayName("SEC-UDS-021: Preserve password hash")
    void preservesPasswordHash() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertEquals(
                "$2a$12$ExamplePasswordHash",
                details.getPassword()
        );
    }

    @Test
    @DisplayName("SEC-UDS-022: Return same account ID")
    void preservesAccountId() {

        mockSuccessfulLookup();

        CustomUserDetails details =
                service.loadUserByUsername("nifras@example.com");

        assertEquals(1L, details.getId());
    }
}