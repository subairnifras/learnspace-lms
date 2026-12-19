package com.learnspace.lms.security.authorization;

import com.learnspace.lms.config.MethodSecurityConfig;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithAnonymousUser;

import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(
        classes = RoleAuthorizationTest.TestConfiguration.class
)
class RoleAuthorizationTest {

    @Autowired
    private ProtectedService protectedService;

    // ==========================================
    // Test-only Spring configuration
    // ==========================================

    @Configuration(proxyBeanMethods = false)
    @Import(MethodSecurityConfig.class)
    static class TestConfiguration {

        @Bean
        ProtectedService protectedService() {
            return new ProtectedService();
        }
    }

    // ==========================================
    // Test-only protected service
    // ==========================================

    public static class ProtectedService {

        @RequireStudent
        public String studentOperation() {
            return "STUDENT_ACCESS_GRANTED";
        }

        @RequireInstructor
        public String instructorOperation() {
            return "INSTRUCTOR_ACCESS_GRANTED";
        }

        @RequireAdmin
        public String adminOperation() {
            return "ADMIN_ACCESS_GRANTED";
        }
    }

    // ==========================================
    // STUDENT authorization tests
    // ==========================================

    @Test
    @WithMockUser(roles = "STUDENT")
    @DisplayName("RBAC-001: Student can access student operation")
    void studentCanAccessStudentOperation() {

        assertEquals(
                "STUDENT_ACCESS_GRANTED",
                protectedService.studentOperation()
        );
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    @DisplayName("RBAC-002: Student cannot access instructor operation")
    void studentCannotAccessInstructorOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.instructorOperation()
        );
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    @DisplayName("RBAC-003: Student cannot access admin operation")
    void studentCannotAccessAdminOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }

    // ==========================================
    // INSTRUCTOR authorization tests
    // ==========================================

    @Test
    @WithMockUser(roles = "INSTRUCTOR")
    @DisplayName("RBAC-004: Instructor can access instructor operation")
    void instructorCanAccessInstructorOperation() {

        assertEquals(
                "INSTRUCTOR_ACCESS_GRANTED",
                protectedService.instructorOperation()
        );
    }

    @Test
    @WithMockUser(roles = "INSTRUCTOR")
    @DisplayName("RBAC-005: Instructor cannot access student operation")
    void instructorCannotAccessStudentOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.studentOperation()
        );
    }

    @Test
    @WithMockUser(roles = "INSTRUCTOR")
    @DisplayName("RBAC-006: Instructor cannot access admin operation")
    void instructorCannotAccessAdminOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }

    // ==========================================
    // ADMIN authorization tests
    // ==========================================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("RBAC-007: Admin can access admin operation")
    void adminCanAccessAdminOperation() {

        assertEquals(
                "ADMIN_ACCESS_GRANTED",
                protectedService.adminOperation()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("RBAC-008: Admin does not automatically inherit student role")
    void adminDoesNotInheritStudentRole() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.studentOperation()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("RBAC-009: Admin does not automatically inherit instructor role")
    void adminDoesNotInheritInstructorRole() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.instructorOperation()
        );
    }

    // ==========================================
    // Anonymous access tests
    // ==========================================

    @Test
    @WithAnonymousUser
    @DisplayName("RBAC-010: Anonymous user cannot access student operation")
    void anonymousCannotAccessStudentOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.studentOperation()
        );
    }

    @Test
    @WithAnonymousUser
    @DisplayName("RBAC-011: Anonymous user cannot access instructor operation")
    void anonymousCannotAccessInstructorOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.instructorOperation()
        );
    }

    @Test
    @WithAnonymousUser
    @DisplayName("RBAC-012: Anonymous user cannot access admin operation")
    void anonymousCannotAccessAdminOperation() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }

    // ==========================================
    // Multiple-role authorization tests
    // ==========================================

    @Test
    @WithMockUser(roles = {"STUDENT", "INSTRUCTOR"})
    @DisplayName("RBAC-013: Student and instructor roles grant matching access")
    void studentAndInstructorRolesGrantMatchingAccess() {

        assertEquals(
                "STUDENT_ACCESS_GRANTED",
                protectedService.studentOperation()
        );

        assertEquals(
                "INSTRUCTOR_ACCESS_GRANTED",
                protectedService.instructorOperation()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "INSTRUCTOR"})
    @DisplayName("RBAC-014: Admin and instructor roles grant matching access")
    void adminAndInstructorRolesGrantMatchingAccess() {

        assertEquals(
                "ADMIN_ACCESS_GRANTED",
                protectedService.adminOperation()
        );

        assertEquals(
                "INSTRUCTOR_ACCESS_GRANTED",
                protectedService.instructorOperation()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.studentOperation()
        );
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "STUDENT"})
    @DisplayName("RBAC-015: Admin and student roles grant matching access")
    void adminAndStudentRolesGrantMatchingAccess() {

        assertEquals(
                "ADMIN_ACCESS_GRANTED",
                protectedService.adminOperation()
        );

        assertEquals(
                "STUDENT_ACCESS_GRANTED",
                protectedService.studentOperation()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.instructorOperation()
        );
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "INSTRUCTOR", "STUDENT"})
    @DisplayName("RBAC-016: User with all roles can access all operations")
    void userWithAllRolesCanAccessAllOperations() {

        assertEquals(
                "ADMIN_ACCESS_GRANTED",
                protectedService.adminOperation()
        );

        assertEquals(
                "INSTRUCTOR_ACCESS_GRANTED",
                protectedService.instructorOperation()
        );

        assertEquals(
                "STUDENT_ACCESS_GRANTED",
                protectedService.studentOperation()
        );
    }

    // ==========================================
    // Additional authorization restrictions
    // ==========================================

    @Test
    @WithMockUser(roles = "UNKNOWN")
    @DisplayName("RBAC-017: Unknown role grants no protected access")
    void unknownRoleGrantsNoProtectedAccess() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.studentOperation()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.instructorOperation()
        );

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    @DisplayName("RBAC-018: Authority without ROLE prefix grants no admin access")
    void authorityWithoutRolePrefixGrantsNoAdminAccess() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }

    @Test
    @DisplayName("RBAC-019: Missing authentication grants no protected access")
    void EME9M9cSy9FvfHvcx2gMPkp1H5Dj4YaKufPRsAyon8Tf() {

        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> protectedService.studentOperation()
        );

        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> protectedService.instructorOperation()
        );

        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> protectedService.adminOperation()
        );
    }

    @Test
    @WithMockUser(roles = "admin")
    @DisplayName("RBAC-020: Role names are case-sensitive")
    void roleNamesAreCaseSensitive() {

        assertThrows(
                AccessDeniedException.class,
                () -> protectedService.adminOperation()
        );
    }
}