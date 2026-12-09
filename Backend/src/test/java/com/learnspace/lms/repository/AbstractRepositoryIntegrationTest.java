package com.learnspace.lms.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.flyway.url=jdbc:postgresql://localhost:5432/learnspace_lms_test",
        "spring.flyway.user=${TEST_DB_USERNAME:learnspace_user}",
        "spring.flyway.password=${TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.clean-disabled=true"
})
@ActiveProfiles("test")
@Transactional
@Rollback
public abstract class AbstractRepositoryIntegrationTest {

    @Autowired
    protected EntityManager entityManager;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    void verifyTestDatabase() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals(
                "learnspace_lms_test",
                databaseName,
                "Repository tests must use the dedicated test database"
        );
    }

    protected void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}