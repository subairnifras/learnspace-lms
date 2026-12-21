package com.learnspace.lms.repository;

import com.learnspace.lms.entity.Role;
import com.learnspace.lms.entity.User;
import com.learnspace.lms.entity.UserRole;
import com.learnspace.lms.entity.UserRoleId;
import com.learnspace.lms.enums.RoleName;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationRepositoryIntegrationTest
        extends AbstractRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    private String uniqueEmail() {
        return "integration-" + UUID.randomUUID()
                + "@example.test";
    }

    private User createTestUser() {

        User user = new User(
                "Integration",
                "Student",
                uniqueEmail(),
                "test-password-hash"
        );

        return userRepository.saveAndFlush(user);
    }

    // IT005
    @Test
    void shouldCreateAndRetrieveUser() {

        User savedUser = createTestUser();

        Long userId = savedUser.getId();
        String email = savedUser.getEmail();

        assertNotNull(userId);

        flushAndClear();

        User retrievedUser = userRepository
                .findById(userId)
                .orElseThrow();

        assertEquals("Integration", retrievedUser.getFirstName());
        assertEquals("Student", retrievedUser.getLastName());
        assertEquals(email, retrievedUser.getEmail());

        assertTrue(retrievedUser.isActive());
        assertNotNull(retrievedUser.getCreatedAt());
        assertNotNull(retrievedUser.getUpdatedAt());
    }

    // IT006
    @Test
    void shouldNormalizeUserEmail() {

        String email = uniqueEmail();

        User user = new User(
                "Integration",
                "Student",
                "  " + email.toUpperCase(java.util.Locale.ROOT) + "  ",
                "test-password-hash"
        );

        userRepository.saveAndFlush(user);

        flushAndClear();

        User retrievedUser = userRepository
                .findByEmail(email)
                .orElseThrow();

        assertEquals(email, retrievedUser.getEmail());
    }

    // IT007
    @Test
    void shouldFindUserByEmail() {

        User user = createTestUser();

        String email = user.getEmail();
        Long userId = user.getId();

        flushAndClear();

        assertTrue(userRepository.existsByEmail(email));

        User retrievedUser = userRepository
                .findByEmail(email)
                .orElseThrow();

        assertEquals(userId, retrievedUser.getId());
    }

    // IT008
    @Test
    void shouldUpdateUserInformation() {

        User user = createTestUser();

        Long userId = user.getId();

        user.setFirstName("Updated");
        user.setLastName("Student");

        userRepository.saveAndFlush(user);

        flushAndClear();

        User updatedUser = userRepository
                .findById(userId)
                .orElseThrow();

        assertEquals("Updated", updatedUser.getFirstName());
        assertEquals("Student", updatedUser.getLastName());
    }

    // IT009
    @Test
    void shouldFindOnlyActiveUsers() {

        User user = createTestUser();

        String email = user.getEmail();

        assertTrue(
                userRepository
                        .findByEmailAndActiveTrue(email)
                        .isPresent()
        );

        user.setActive(false);

        userRepository.saveAndFlush(user);

        flushAndClear();

        assertTrue(
                userRepository
                        .findByEmail(email)
                        .isPresent()
        );

        assertTrue(
                userRepository
                        .findByEmailAndActiveTrue(email)
                        .isEmpty()
        );
    }

    // IT010
    @Test
    void shouldFindDefaultRoles() {

        assertTrue(roleRepository.existsByName(RoleName.ADMIN));

        assertTrue(roleRepository.existsByName(RoleName.INSTRUCTOR));

        assertTrue(roleRepository.existsByName(RoleName.STUDENT));

        Role studentRole = roleRepository
                .findByName(RoleName.STUDENT)
                .orElseThrow();

        assertEquals(RoleName.STUDENT, studentRole.getName());

        assertNotNull(studentRole.getId());
    }

    // IT011
    @Test
    void shouldAssignRoleToUser() {

        User user = createTestUser();

        Role role = roleRepository
                .findByName(RoleName.STUDENT)
                .orElseThrow();

        Long userId = user.getId();
        Long roleId = role.getId();

        UserRole userRole = new UserRole(user, role);

        userRoleRepository.saveAndFlush(userRole);

        flushAndClear();

        UserRoleId id = new UserRoleId(userId, roleId);

        UserRole retrievedUserRole = userRoleRepository
                .findById(id)
                .orElseThrow();

        assertEquals(userId, retrievedUserRole.getUser().getId());

        assertEquals(roleId, retrievedUserRole.getRole().getId());

        assertNotNull(retrievedUserRole.getAssignedAt());
    }

    // IT012
    @Test
    void shouldFindUserRoles() {

        User user = createTestUser();

        Role role = roleRepository
                .findByName(RoleName.STUDENT)
                .orElseThrow();

        Long userId = user.getId();
        Long roleId = role.getId();

        userRoleRepository.saveAndFlush(
                new UserRole(user, role)
        );

        flushAndClear();

        assertTrue(
                userRoleRepository
                        .existsByUser_IdAndRole_Id(userId, roleId)
        );

        assertTrue(
                userRoleRepository
                        .existsByUser_IdAndRole_Name(
                                userId,
                                RoleName.STUDENT
                        )
        );

        assertEquals(
                1,
                userRoleRepository
                        .findAllByUser_Id(userId)
                        .size()
        );

        assertTrue(
                userRoleRepository
                        .findAllByRole_Id(roleId)
                        .stream()
                        .anyMatch(userRole ->
                                userRole.getUser()
                                        .getId()
                                        .equals(userId))
        );
    }

    // IT013
    @Test
    void shouldRemoveUserRole() {

        User user = createTestUser();

        Role role = roleRepository
                .findByName(RoleName.STUDENT)
                .orElseThrow();

        UserRole userRole = userRoleRepository.saveAndFlush(
                new UserRole(user, role)
        );

        UserRoleId id = userRole.getId();

        userRoleRepository.delete(userRole);

        flushAndClear();

        assertFalse(userRoleRepository.existsById(id));

        assertTrue(userRepository.existsById(id.getUserId()));

        assertTrue(roleRepository.existsById(id.getRoleId()));
    }

    // IT014
    @Test
    void shouldDeleteUserWithoutDependencies() {

        User user = createTestUser();

        Long userId = user.getId();

        userRepository.delete(user);

        flushAndClear();

        assertFalse(userRepository.existsById(userId));
    }
}