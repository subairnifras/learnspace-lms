package com.learnspace.lms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class LmsApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void connectsToCorrectTestDatabase() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals(
                "learnspace_lms_test",
                databaseName,
                "Integration tests must use the dedicated test database"
        );
    }

    @Test
    void allFlywayMigrationsAreApplied() {

        Long successfulMigrations = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM flyway_schema_history
                WHERE success = TRUE
                """,
                Long.class
        );

        assertEquals(
                12L,
                successfulMigrations.longValue()
        );
    }

    @Test
    void defaultRolesExist() {

        Long roleCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM roles
                WHERE name IN ('ADMIN', 'INSTRUCTOR', 'STUDENT')
                """,
                Long.class
        );

        assertEquals(
                3L,
                roleCount.longValue()
        );
    }
}