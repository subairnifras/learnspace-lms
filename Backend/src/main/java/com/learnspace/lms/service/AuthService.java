package com.learnspace.lms.service;

import com.learnspace.lms.dto.auth.AuthResponse;
import com.learnspace.lms.dto.auth.LoginRequest;
import com.learnspace.lms.dto.auth.RegisterRequest;
import com.learnspace.lms.dto.auth.UserResponse;

import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;

import com.learnspace.lms.enums.RoleName;

import com.learnspace.lms.exception.DuplicateEmailException;

import com.learnspace.lms.repository.RoleRepository;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.repository.UserRoleRepository;

import com.learnspace.lms.security.CustomUserDetails;
import com.learnspace.lms.security.CustomUserDetailsService;
import com.learnspace.lms.security.JwtService;

import org.hibernate.exception.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private static final String ACCOUNT_NOT_FOUND =
            "Invalid email or password";

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final UserRoleRepository userRoleRepository;

    private final PasswordEncoder passwordEncoder;

    private volatile String dummyPasswordHash;

    private final CustomUserDetailsService userDetailsService;

    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            PasswordEncoder passwordEncoder,
            CustomUserDetailsService userDetailsService,
            JwtService jwtService
    ) {

        this.userRepository = Objects.requireNonNull(userRepository);

        this.roleRepository = Objects.requireNonNull(roleRepository);

        this.userRoleRepository =
                Objects.requireNonNull(userRoleRepository);

        this.passwordEncoder =
                Objects.requireNonNull(passwordEncoder);

        this.userDetailsService =
                Objects.requireNonNull(userDetailsService);

        this.jwtService = Objects.requireNonNull(jwtService);
    }

    // ==========================================
    // USER REGISTRATION
    // ==========================================

    /**
     * Registers a new student account.
     *
     * Public registration always assigns STUDENT.
     * Clients cannot select ADMIN or INSTRUCTOR roles.
     */

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        Objects.requireNonNull(
                request,
                "Registration request is required"
        );

        String email = request.email();

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required"
            );
        }

        // Normalize email before database operations.

        email = email.trim().toLowerCase(Locale.ROOT);

        // Check for an existing email.

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }

        // Find the predefined STUDENT role.

        Role studentRole = roleRepository
                .findByName(RoleName.STUDENT)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "STUDENT role is not configured"
                        )
                );

        // Encode the password using BCrypt.

        String passwordHash = passwordEncoder.encode(
                request.password()
        );

        // Create the user account.

        User user = new User(
                request.firstName(),
                request.lastName(),
                email,
                passwordHash
        );

        User savedUser;

        try {

            savedUser = userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {

            // Identify the specific email uniqueness violation.

            if (isEmailUniqueConstraintViolation(exception)) {

                throw new DuplicateEmailException(exception);
            }

            // Preserve unrelated database integrity failures.

            throw exception;
        }

        // Assign the STUDENT role.

        UserRole userRole = new UserRole(
                savedUser,
                studentRole
        );

        userRoleRepository.save(userRole);

        // Create the authenticated principal.

        CustomUserDetails principal = new CustomUserDetails(
                savedUser,
                Set.of(RoleName.STUDENT)
        );

        try {

            // Generate JWT access token.

            String accessToken = jwtService.generateAccessToken(
                    principal
            );

            // Return the authentication response.

            return createAuthResponse(
                    accessToken,
                    principal
            );

        } finally {

            // Remove credentials from the temporary principal.

            principal.eraseCredentials();
        }
    }

    // ==========================================
    // USER LOGIN
    // ==========================================

    /**
     * Authenticates an existing user.
     *
     * Invalid email and password combinations
     * return the same generic authentication error.
     *
     * Unknown accounts perform dummy BCrypt verification
     * to reduce account-enumeration timing differences.
     */

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        Objects.requireNonNull(
                request,
                "Login request is required"
        );

        // Load user authentication information.

        CustomUserDetails principal;

        try {

            principal = userDetailsService.loadUserByUsername(
                    request.email()
            );

        } catch (UsernameNotFoundException exception) {

            // Perform dummy verification for unavailable accounts.

            per9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8(
                    request.password()
            );

            // Return a generic authentication failure.

            throw new BadCredentialsException(
                    ACCOUNT_NOT_FOUND
            );
        }

        try {

            // Verify the password even for inactive accounts.

            boolean passwordMatches = passwordEncoder.matches(
                    request.password(),
                    principal.getPassword()
            );

            // Reject invalid credentials or unavailable accounts.

            if (!passwordMatches
                    || !principal.isEnabled()
                    || !principal.isAccountNonLocked()
                    || !principal.isAccountNonExpired()
                    || !principal.isCredentialsNonExpired()) {

                throw new BadCredentialsException(
                        ACCOUNT_NOT_FOUND
                );
            }

            // Generate JWT access token.

            String accessToken = jwtService.generateAccessToken(
                    principal
            );

            // Return authenticated user information.

            return createAuthResponse(
                    accessToken,
                    principal
            );

        } finally {

            // Remove credentials regardless of authentication outcome.

            principal.eraseCredentials();
        }
    }

    // ==========================================
    // DUMMY PASSWORD VERIFICATION
    // ==========================================

    /**
     * Performs BCrypt verification for unavailable accounts
     * to reduce account-enumeration timing differences.
     *
     * The dummy hash is initialized once and reused.
     */

    private void per9yMnTm4NSzvG9rrwjM2ec8xZgh1cafXH8(
            String password
    ) {

        if (dummyPasswordHash == null) {

            synchronized (this) {

                if (dummyPasswordHash == null) {

                    dummyPasswordHash = passwordEncoder.encode(
                            UUID.randomUUID().toString()
                    );
                }
            }
        }

        passwordEncoder.matches(
                password,
                dummyPasswordHash
        );
    }

    // ==========================================
    // AUTHENTICATION RESPONSE
    // ==========================================

    private AuthResponse createAuthResponse(
            String accessToken,
            CustomUserDetails principal
    ) {

        UserResponse userResponse = new UserResponse(
                principal.getId(),
                principal.getFirstName(),
                principal.getLastName(),
                principal.getEmail(),
                principal.getRoles()
        );

        long expiresIn = jwtService
                .getAccessTokenTtl()
                .getSeconds();

        return new AuthResponse(
                accessToken,
                expiresIn,
                userResponse
        );
    }

    // ==========================================
    // DATABASE CONSTRAINT VALIDATION
    // ==========================================

    /**
     * Determines whether a database integrity violation
     * was caused by the users email uniqueness constraint.
     *
     * Only uk_users_email is treated as a duplicate email.
     * Other database integrity violations remain unchanged.
     */

    private static boolean isEmailUniqueConstraintViolation(
            Throwable exception
    ) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof ConstraintViolationException violation) {

                return "23505".equals(violation.getSQLState())
                        && "uk_users_email".equals(
                        violation.getConstraintName()
                );
            }

            current = current.getCause();
        }

        return false;
    }
}