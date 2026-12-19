package com.learnspace.lms.security;

import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.enums.RoleName;
import com.learnspace.lms.repository.UserRepository;
import com.learnspace.lms.repository.UserRoleRepository;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Database-backed user details service for LearnSpace LMS.
 *
 * Loads user account information and assigned roles
 * for Spring Security authentication.
 */
@Service
@Transactional(readOnly = true)
public class CustomUserDetailsService
        implements UserDetailsService {

    private static final String ACCOUNT_NOT_FOUND_MESSAGE =
            "User account is unavailable";

    private final UserRepository userRepository;

    private final UserRoleRepository userRoleRepository;

    /**
     * Creates the user details service using constructor
     * dependency injection.
     */
    public CustomUserDetailsService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository
    ) {

        this.userRepository = Objects.requireNonNull(
                userRepository,
                "User repository is required"
        );

        this.userRoleRepository = Objects.requireNonNull(
                userRoleRepository,
                "User role repository is required"
        );
    }

    // ==========================================
    // Email-based authentication lookup
    // ==========================================

    /**
     * Loads a user account using its normalized email.
     *
     * @param username submitted email address
     * @return LearnSpace user authentication details
     * @throws UsernameNotFoundException if the account
     *         cannot be used for authentication
     */
    @Override
    public CustomUserDetails loadUserByUsername(
            String username
    ) {

        String email = normalizeEmail(username);

        User user = userRepository.findByEmail(email)
                .orElseThrow(
                        CustomUserDetailsService::accountNotFound
                );

        return createUserDetails(user);
    }

    // ==========================================
    // ID-based authentication lookup
    // ==========================================

    /**
     * Loads a user account using its immutable database ID.
     *
     * Intended for future JWT authentication and
     * current-account verification.
     *
     * @param userId database user ID
     * @return LearnSpace user authentication details
     */
    public CustomUserDetails loadUserById(Long userId) {

        if (userId == null || userId <= 0) {
            throw accountNotFound();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(
                        CustomUserDetailsService::accountNotFound
                );

        return createUserDetails(user);
    }

    // ==========================================
    // Database role mapping
    // ==========================================

    /**
     * Converts the database account and assigned roles
     * into a detached Spring Security principal.
     */
    private CustomUserDetails createUserDetails(User user) {

        Set<RoleName> roles = userRoleRepository
                .findAllByUser_Id(user.getId())
                .stream()
                .map(UserRole::getRole)
                .map(role -> role.getName())
                .collect(Collectors.toUnmodifiableSet());

        if (roles.isEmpty()) {
            throw accountNotFound();
        }

        return new CustomUserDetails(user, roles);
    }

    // ==========================================
    // Input normalization
    // ==========================================

    private static String normalizeEmail(String username) {

        if (username == null) {
            throw accountNotFound();
        }

        String normalized = username
                .trim()
                .toLowerCase(Locale.ROOT);

        if (normalized.isBlank()
                || normalized.length() > 255) {

            throw accountNotFound();
        }

        return normalized;
    }

    // ==========================================
    // Generic authentication exception
    // ==========================================

    private static UsernameNotFoundException accountNotFound() {

        return new UsernameNotFoundException(
                ACCOUNT_NOT_FOUND_MESSAGE
        );
    }
}