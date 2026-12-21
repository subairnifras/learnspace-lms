package com.learnspace.lms.security;

import com.learnspace.lms.config.PasswordEncoderConfig;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Spring bean registration and dependency
 * injection for the LearnSpace password encoder.
 *
 * Uses a lightweight Spring application context.
 * No database connection is required.
 */
class PasswordEncoderConfigurationTest {

    private static AnnotationConfigApplicationContext context;

    @BeforeAll
    static void setUp() {

        context = new AnnotationConfigApplicationContext();

        context.register(
                PasswordEncoderConfig.class,
                PasswordEncoderConsumer.class
        );

        context.refresh();
    }

    @AfterAll
    static void tearDown() {

        if (context != null) {
            context.close();
        }
    }

    // ==========================================
    // Spring bean registration
    // ==========================================

    @Test
    @DisplayName("PWD-021: PasswordEncoder bean is registered")
    void test021() {

        assertTrue(
                context.containsBean("passwordEncoder")
        );

        assertNotNull(
                context.getBean(PasswordEncoder.class)
        );
    }

    @Test
    @DisplayName("PWD-022: Exactly one PasswordEncoder bean")
    void test022() {

        String[] beanNames =
                context.getBeanNamesForType(
                        PasswordEncoder.class
                );

        assertEquals(1, beanNames.length);

        assertEquals(
                "passwordEncoder",
                beanNames[0]
        );
    }

    @Test
    @DisplayName("PWD-023: Registered encoder uses BCrypt")
    void test023() {

        PasswordEncoder encoder =
                context.getBean(PasswordEncoder.class);

        assertInstanceOf(
                BCryptPasswordEncoder.class,
                encoder
        );
    }

    @Test
    @DisplayName("PWD-024: PasswordEncoder uses singleton scope")
    void test024() {

        PasswordEncoder first =
                context.getBean(PasswordEncoder.class);

        PasswordEncoder second =
                context.getBean(PasswordEncoder.class);

        assertSame(first, second);

        assertTrue(
                context.isSingleton("passwordEncoder")
        );
    }

    // ==========================================
    // Constructor-based dependency injection
    // ==========================================

    @Test
    @DisplayName("PWD-025: Constructor dependency injection works")
    void test025() {

        PasswordEncoderConsumer consumer =
                context.getBean(
                        PasswordEncoderConsumer.class
                );

        PasswordEncoder encoder =
                context.getBean(PasswordEncoder.class);

        assertNotNull(consumer);

        assertSame(
                encoder,
                consumer.getPasswordEncoder()
        );
    }

    @Test
    @DisplayName("PWD-026: Injected encoder produces valid hashes")
    void test026() {

        PasswordEncoderConsumer consumer =
                context.getBean(
                        PasswordEncoderConsumer.class
                );

        PasswordEncoder encoder =
                consumer.getPasswordEncoder();

        String original = "ExamplePassword123!";

        String hash = encoder.encode(original);

        assertNotEquals(original, hash);

        assertEquals(60, hash.length());

        assertTrue(
                hash.startsWith("$2b$12$")
        );

        assertTrue(
                encoder.matches(original, hash)
        );

        assertFalse(
                encoder.matches(
                        "IncorrectPassword123!",
                        hash
                )
        );
    }

    // ==========================================
    // Test-only dependency injection consumer
    // ==========================================

    static class PasswordEncoderConsumer {

        private final PasswordEncoder passwordEncoder;

        PasswordEncoderConsumer(
                PasswordEncoder passwordEncoder
        ) {

            this.passwordEncoder = passwordEncoder;
        }

        PasswordEncoder getPasswordEncoder() {

            return passwordEncoder;
        }
    }
}