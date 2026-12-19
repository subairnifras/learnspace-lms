package com.learnspace.lms.service;

import com.learnspace.lms.dto.auth.AuthResponse;
import com.learnspace.lms.dto.auth.LoginRequest;
import com.learnspace.lms.dto.auth.RegisterRequest;
import com.learnspace.lms.exception.DuplicateEmailException;

import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.User;

import com.learnspace.lms.enums.RoleName;

import com.learnspace.lms.repository.RoleRepository;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.repository.UserRoleRepository;

import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.security.CustomUserDetailsService;
import com.learnspace.lms.security.JwtService;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User user;

    private Role studentRole;

    private CustomUserDetails principal;

    private static final String EMAIL =
            "student@example.com";

    private static final String PASSWORD =
            "ExamplePassword123!";

    private static final String PASSWORD_HASH =
            "$2b$12$exampleEncodedPasswordHash";

    private static final String ACCESS_TOKEN =
            "test.jwt.access.token";

    @BeforeEach
    void setUp() {

        user = createUser(1L, true);

        studentRole = createRole(
                3L,
                RoleName.STUDENT
        );

        principal = new CustomUserDetails(
                user,
                Set.of(RoleName.STUDENT)
        );
    }

    // ==========================================
    // REGISTRATION TESTS
    // ==========================================

    @Test
    @DisplayName("AUTH-SVC-001: Successful student registration")
    void registersStudentSuccessfully() {

        RegisterRequest request = registrationRequest();

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(roleRepository.findByName(RoleName.STUDENT))
                .thenReturn(Optional.of(studentRole));

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        when(userRepository.saveAndFlush(any(User.class)))
                .thenReturn(user);

        when(jwtService.generateAccessToken(any(CustomUserDetails.class)))
                .thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenTtl())
                .thenReturn(Duration.ofMinutes(15));

        AuthResponse response = authService.register(request);

        assertNotNull(response);

        assertEquals(ACCESS_TOKEN, response.accessToken());

        assertEquals("Bearer", response.tokenType());

        assertEquals(900, response.expiresIn());

        assertEquals(1L, response.user().id());

        assertEquals(EMAIL, response.user().email());

        assertEquals(
                Set.of(RoleName.STUDENT),
                response.user().roles()
        );

        verify(userRepository).existsByEmail(EMAIL);

        verify(passwordEncoder).encode(PASSWORD);

        verify(userRepository).saveAndFlush(any(User.class));

        verify(userRoleRepository).save(any());

        verify(jwtService).generateAccessToken(
                any(CustomUserDetails.class)
        );
    }

    @Test
    @DisplayName("AUTH-SVC-002: Reject duplicate email")
    void rejectsDuplicateEmail() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        assertThrows(
                DuplicateEmailException.class,
                () -> authService.register(registrationRequest())
        );

         verify(userRepository, never())
                .saveAndFlush(any(User.class));

        verify(passwordEncoder, never())
                .encode(any());
    }

    @Test
    @DisplayName("AUTH-SVC-003: Reject registration when STUDENT role is missing")
    void rejectsRegistrationWhenStudentRoleMissing() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(roleRepository.findByName(RoleName.STUDENT))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> authService.register(registrationRequest())
        );

        verify(userRepository, never())
                .saveAndFlush(any(User.class));
    }

    @Test
    @DisplayName("AUTH-SVC-004: Encode password before saving")
    void encodesPasswordBeforeSaving() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(roleRepository.findByName(RoleName.STUDENT))
                .thenReturn(Optional.of(studentRole));

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        when(userRepository.saveAndFlush(any(User.class)))
                .thenReturn(user);

        when(jwtService.generateAccessToken(any(CustomUserDetails.class)))
                .thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenTtl())
                .thenReturn(Duration.ofMinutes(15));

        authService.register(registrationRequest());

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).saveAndFlush(captor.capture());

        assertEquals(
                PASSWORD_HASH,
                captor.getValue().getPasswordHash()
        );

        assertNotEquals(
                PASSWORD,
                captor.getValue().getPasswordHash()
        );
    }

    @Test
    @DisplayName("AUTH-SVC-005: Assign STUDENT role during registration")
    void assignsStudentRoleDuringRegistration() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(roleRepository.findByName(RoleName.STUDENT))
                .thenReturn(Optional.of(studentRole));

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        when(userRepository.saveAndFlush(any(User.class)))
                .thenReturn(user);

        when(jwtService.generateAccessToken(any(CustomUserDetails.class)))
                .thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenTtl())
                .thenReturn(Duration.ofMinutes(15));

        authService.register(registrationRequest());

        ArgumentCaptor<com.learnspace.lms.entity.UserRole> captor =
                ArgumentCaptor.forClass(
                        com.learnspace.lms.entity.UserRole.class
                );

        verify(userRoleRepository).save(captor.capture());

        assertEquals(
                RoleName.STUDENT,
                captor.getValue().getRole().getName()
        );
    }

    @Test
    @DisplayName("AUTH-SVC-006: Reject concurrent duplicate registration")
    void rejectsConcurrentDuplicateRegistration() {

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(roleRepository.findByName(RoleName.STUDENT))
                .thenReturn(Optional.of(studentRole));

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        ConstraintViolationException constraintException =
                new ConstraintViolationException(
                        "Duplicate email",
                        new SQLException("Duplicate email", "23505"),
                        "uk_users_email"
                );

        DataIntegrityViolationException databaseException =
                new DataIntegrityViolationException(
                        "Duplicate email", constraintException
                );

        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(databaseException);

        DuplicateEmailException exception = assertThrows(
                DuplicateEmailException.class,
                () -> authService.register(registrationRequest())
        );

        assertSame(databaseException, exception.getCause());

        verify(userRoleRepository, never())
                .save(any());

        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("AUTH-SVC-007: Reject null registration request")
    void rejectsNullRegistrationRequest() {

        assertThrows(
                NullPointerException.class,
                () -> authService.register(null)
        );

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // LOGIN TESTS
    // ==========================================

    @Test
    @DisplayName("AUTH-SVC-008: Successful login")
    void logsInSuccessfully() {

        LoginRequest request = loginRequest();

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(principal);

        when(passwordEncoder.matches(
                PASSWORD,
                PASSWORD_HASH
        )).thenReturn(true);

        when(jwtService.generateAccessToken(principal))
                .thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenTtl())
                .thenReturn(Duration.ofMinutes(15));

        AuthResponse response = authService.login(request);

        assertNotNull(response);

        assertEquals(ACCESS_TOKEN, response.accessToken());

        assertEquals("Bearer", response.tokenType());

        assertEquals(900, response.expiresIn());

        assertEquals(EMAIL, response.user().email());

        assertEquals(
                Set.of(RoleName.STUDENT),
                response.user().roles()
        );

        verify(userDetailsService)
                .loadUserByUsername(EMAIL);

        verify(passwordEncoder)
                .matches(PASSWORD, PASSWORD_HASH);

        verify(jwtService)
                .generateAccessToken(principal);
    }

    @Test
    @DisplayName("AUTH-SVC-009: Reject incorrect password")
    void rejectsIncorrectPassword() {

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(principal);

        when(passwordEncoder.matches(
                PASSWORD,
                PASSWORD_HASH
        )).thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(loginRequest())
        );

        verify(jwtService, never())
                .generateAccessToken(any(CustomUserDetails.class));
    }

    @Test
    @DisplayName("AUTH-SVC-010: Reject unknown email")
    void rejectsUnknownEmail() {

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenThrow(new UsernameNotFoundException(
                        "User account is unavailable"
                ));

        when(passwordEncoder.encode(anyString()))
                .thenReturn(PASSWORD_HASH);

        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
                .thenReturn(false);

        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(loginRequest())
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(passwordEncoder).encode(anyString());

        verify(passwordEncoder).matches(
                PASSWORD,
                PASSWORD_HASH
        );

        verifyNoInteractions(jwtService);

    }

    @Test
    @DisplayName("AUTH-SVC-011: Reject inactive account")
    void rejectsInactiveAccount() {

        User inactiveUser = createUser(1L, false);

        CustomUserDetails inactivePrincipal =
                new CustomUserDetails(
                    inactiveUser,
                    Set.of(RoleName.STUDENT)
                );

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(inactivePrincipal);

        when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
                .thenReturn(true);

        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(loginRequest())
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verify(passwordEncoder).matches(
                PASSWORD,
                PASSWORD_HASH
        );

        assertNull(inactivePrincipal.getPassword());

        verifyNoInteractions(jwtService);

    }

    @Test
    @DisplayName("AUTH-SVC-012: Reject null login request")
    void rejectsNullLoginRequest() {

        assertThrows(
                NullPointerException.class,
                () -> authService.login(null)
        );

        verifyNoInteractions(userDetailsService);
    }

    // ==========================================
    // RESPONSE TESTS
    // ==========================================

    @Test
    @DisplayName("AUTH-SVC-013: Return correct user information")
    void returnsCorrectUserInformation() {

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(principal);

        when(passwordEncoder.matches(
                PASSWORD,
                PASSWORD_HASH
        )).thenReturn(true);

        when(jwtService.generateAccessToken(principal))
                .thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenTtl())
                .thenReturn(Duration.ofMinutes(15));

        AuthResponse response = authService.login(loginRequest());

        assertEquals(1L, response.user().id());

        assertEquals("Nifras", response.user().firstName());

        assertEquals("Subair", response.user().lastName());

        assertEquals(EMAIL, response.user().email());

        assertFalse(
                response.user().toString().contains(PASSWORD_HASH)
        );
    }

    @Test
    @DisplayName("AUTH-SVC-014: Do not expose password hash in response")
    void doesNotExposePasswordHash() {

        when(userDetailsService.loadUserByUsername(EMAIL))
                .thenReturn(principal);

        when(passwordEncoder.matches(
                PASSWORD,
                PASSWORD_HASH
        )).thenReturn(true);

        when(jwtService.generateAccessToken(principal))
                .thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenTtl())
                .thenReturn(Duration.ofMinutes(15));

        AuthResponse response = authService.login(loginRequest());

        assertFalse(
                response.toString().contains(PASSWORD_HASH)
        );

        assertFalse(
                response.user().toString().contains(PASSWORD_HASH)
        );
    }

// ==========================================
// ADDITIONAL SECURITY TESTS
// ==========================================

@Test
@DisplayName("AUTH-SVC-015: Preserve unrelated constraint violations")
void preservesUnrelatedConstraintViolations() {

    when(userRepository.existsByEmail(EMAIL))
            .thenReturn(false);

    when(roleRepository.findByName(RoleName.STUDENT))
            .thenReturn(Optional.of(studentRole));

    when(passwordEncoder.encode(PASSWORD))
            .thenReturn(PASSWORD_HASH);

    ConstraintViolationException violation =
            new ConstraintViolationException(
                    "Unrelated constraint violation",
                    new SQLException("Constraint violation", "23505"),
                    "another_unique_constraint"
            );

    DataIntegrityViolationException failure =
            new DataIntegrityViolationException(
                    "Database integrity failure",
                    violation
            );

    when(userRepository.saveAndFlush(any(User.class)))
            .thenThrow(failure);

    assertSame(
            failure,
            assertThrows(
                    DataIntegrityViolationException.class,
                    () -> authService.register(registrationRequest())
            )
    );

    verifyNoInteractions(userRoleRepository, jwtService);
}

@Test
@DisplayName("AUTH-SVC-016: Preserve generic integrity violations")
void preservesGenericIntegrityViolations() {

    when(userRepository.existsByEmail(EMAIL))
            .thenReturn(false);

    when(roleRepository.findByName(RoleName.STUDENT))
            .thenReturn(Optional.of(studentRole));

    when(passwordEncoder.encode(PASSWORD))
            .thenReturn(PASSWORD_HASH);

    DataIntegrityViolationException failure =
            new DataIntegrityViolationException(
                    "Database integrity failure"
            );

    when(userRepository.saveAndFlush(any(User.class)))
            .thenThrow(failure);

    assertSame(
            failure,
            assertThrows(
                    DataIntegrityViolationException.class,
                    () -> authService.register(registrationRequest())
            )
    );

    verifyNoInteractions(userRoleRepository, jwtService);
}

@Test
@DisplayName("AUTH-SVC-017: Require correct SQLSTATE")
void requiresCorrectSqlState() {

    when(userRepository.existsByEmail(EMAIL))
            .thenReturn(false);

    when(roleRepository.findByName(RoleName.STUDENT))
            .thenReturn(Optional.of(studentRole));

    when(passwordEncoder.encode(PASSWORD))
            .thenReturn(PASSWORD_HASH);

    ConstraintViolationException violation =
            new ConstraintViolationException(
                    "Constraint violation",
                    new SQLException("Constraint violation", "23503"),
                    "uk_users_email"
            );

    DataIntegrityViolationException failure =
            new DataIntegrityViolationException(
                    "Database integrity failure",
                    violation
            );

    when(userRepository.saveAndFlush(any(User.class)))
            .thenThrow(failure);

    assertSame(
            failure,
            assertThrows(
                    DataIntegrityViolationException.class,
                    () -> authService.register(registrationRequest())
            )
    );

    verifyNoInteractions(userRoleRepository, jwtService);
}

@Test
@DisplayName("AUTH-SVC-018: Propagate database failures during login")
void propagatesDatabaseFailures() {

    DataAccessResourceFailureException failure =
            new DataAccessResourceFailureException(
                    "Database unavailable"
            );

    when(userDetailsService.loadUserByUsername(EMAIL))
            .thenThrow(failure);

    assertSame(
            failure,
            assertThrows(
                    DataAccessResourceFailureException.class,
                    () -> authService.login(loginRequest())
            )
    );

    verifyNoInteractions(passwordEncoder, jwtService);
}

@Test
@DisplayName("AUTH-SVC-019: Erase credentials after successful login")
void erasesCredentialsAfterSuccessfulLogin() {

    when(userDetailsService.loadUserByUsername(EMAIL))
            .thenReturn(principal);

    when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
            .thenReturn(true);

    when(jwtService.generateAccessToken(principal))
            .thenReturn(ACCESS_TOKEN);

    when(jwtService.getAccessTokenTtl())
            .thenReturn(Duration.ofMinutes(15));

    authService.login(loginRequest());

    assertNull(principal.getPassword());

    assertEquals(PASSWORD_HASH, user.getPasswordHash());
}

@Test
@DisplayName("AUTH-SVC-020: Erase credentials after failed login")
void erasesCredentialsAfterFailedLogin() {

    when(userDetailsService.loadUserByUsername(EMAIL))
            .thenReturn(principal);

    when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
            .thenReturn(false);

    assertThrows(
            BadCredentialsException.class,
            () -> authService.login(loginRequest())
    );

    assertNull(principal.getPassword());

    assertEquals(PASSWORD_HASH, user.getPasswordHash());

    verifyNoInteractions(jwtService);
}

@Test
@DisplayName("AUTH-SVC-021: Erase credentials when JWT generation fails")
void erasesCredentialsWhenJwtGenerationFails() {

    when(userDetailsService.loadUserByUsername(EMAIL))
            .thenReturn(principal);

    when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
            .thenReturn(true);

    IllegalStateException failure =
            new IllegalStateException("JWT generation failed");

    when(jwtService.generateAccessToken(principal))
            .thenThrow(failure);

    assertSame(
            failure,
            assertThrows(
                    IllegalStateException.class,
                    () -> authService.login(loginRequest())
            )
    );

    assertNull(principal.getPassword());

    assertEquals(PASSWORD_HASH, user.getPasswordHash());
}

@Test
@DisplayName("AUTH-SVC-022: Erase temporary registration credentials")
void erasesRegistrationCredentials() {

    when(userRepository.existsByEmail(EMAIL))
            .thenReturn(false);

    when(roleRepository.findByName(RoleName.STUDENT))
            .thenReturn(Optional.of(studentRole));

    when(passwordEncoder.encode(PASSWORD))
            .thenReturn(PASSWORD_HASH);

    when(userRepository.saveAndFlush(any(User.class)))
            .thenReturn(user);

    when(jwtService.generateAccessToken(any(CustomUserDetails.class)))
            .thenReturn(ACCESS_TOKEN);

    when(jwtService.getAccessTokenTtl())
            .thenReturn(Duration.ofMinutes(15));

    authService.register(registrationRequest());

    ArgumentCaptor<CustomUserDetails> captor =
            ArgumentCaptor.forClass(CustomUserDetails.class);

    verify(jwtService).generateAccessToken(captor.capture());

    assertNull(captor.getValue().getPassword());

    assertEquals(PASSWORD_HASH, user.getPasswordHash());
}

@Test
@DisplayName("AUTH-SVC-023: Reject unknown account despite dummy match")
void rejectsUnknownAccountDespiteDummyMatch() {

    when(userDetailsService.loadUserByUsername(EMAIL))
            .thenThrow(new UsernameNotFoundException(
                    "User account is unavailable"
            ));

    when(passwordEncoder.encode(anyString()))
            .thenReturn(PASSWORD_HASH);

    when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
            .thenReturn(true);

    assertThrows(
            BadCredentialsException.class,
            () -> authService.login(loginRequest())
    );

    verify(passwordEncoder).matches(PASSWORD, PASSWORD_HASH);

    verifyNoInteractions(jwtService);
}

@Test
@DisplayName("AUTH-SVC-024: Reuse initialized dummy password hash")
void reusesDummyPasswordHash() {

    when(userDetailsService.loadUserByUsername(EMAIL))
            .thenThrow(new UsernameNotFoundException(
                    "User account is unavailable"
            ));

    when(passwordEncoder.encode(anyString()))
            .thenReturn(PASSWORD_HASH);

    when(passwordEncoder.matches(PASSWORD, PASSWORD_HASH))
            .thenReturn(false);

    assertThrows(
            BadCredentialsException.class,
            () -> authService.login(loginRequest())
    );

    assertThrows(
            BadCredentialsException.class,
            () -> authService.login(loginRequest())
    );

    verify(passwordEncoder, times(1)).encode(anyString());

    verify(passwordEncoder, times(2))
            .matches(PASSWORD, PASSWORD_HASH);

    verifyNoInteractions(jwtService);
}

    // ==========================================
    // TEST DATA HELPERS
    // ==========================================

    private RegisterRequest registrationRequest() {

        return new RegisterRequest(
                "Nifras",
                "Subair",
                EMAIL,
                PASSWORD
        );
    }

    private LoginRequest loginRequest() {

        return new LoginRequest(
                EMAIL,
                PASSWORD
        );
    }

    private User createUser(Long id, boolean active) {

        User testUser = new User(
                "Nifras",
                "Subair",
                EMAIL,
                PASSWORD_HASH
        );

        ReflectionTestUtils.setField(
                testUser,
                "id",
                id
        );

        testUser.setActive(active);

        return testUser;
    }

    private Role createRole(Long id, RoleName roleName) {

        Role role = new Role(
                roleName,
                roleName.name() + " role"
        );

        ReflectionTestUtils.setField(
                role,
                "id",
                id
        );

        return role;
    }
}
