package com.learnspace.lms.security;

import com.learnspace.lms.config.PasswordEncoderConfig;
import com.learnspace.lms.dto.auth.LoginRequest;
import com.learnspace.lms.dto.auth.RegisterRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BCrypt password encoding and
 * authentication password security boundaries.
 *
 * No Spring Boot startup or database connection is required.
 */
class PasswordEncoderTest {

    private static PasswordEncoder encoder;

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    private static final String SAMPLE_PASSWORD =
            "ExamplePassword123!";

    private static String sampleHash;

    @BeforeAll
    static void setUp() {

        encoder = new PasswordEncoderConfig()
                .passwordEncoder();

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();

        sampleHash = encoder.encode(SAMPLE_PASSWORD);
    }

    @AfterAll
    static void tearDown() {

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    // ==========================================
    // BCrypt configuration
    // ==========================================

    @Test
    @DisplayName("PWD-001: BCrypt encoder implementation")
    void test001() {

        assertInstanceOf(
                BCryptPasswordEncoder.class,
                encoder
        );
    }

    @Test
    @DisplayName("PWD-002: Hash differs from original password")
    void test002() {

        assertNotEquals(
                SAMPLE_PASSWORD,
                sampleHash
        );
    }

    @Test
    @DisplayName("PWD-003: BCrypt hash length is 60")
    void test003() {

        assertEquals(
                60,
                sampleHash.length()
        );
    }

    @Test
    @DisplayName("PWD-004: BCrypt version 2b and strength 12")
    void test004() {

        assertTrue(
                sampleHash.startsWith("$2b$12$")
        );
    }

    // ==========================================
    // Password matching
    // ==========================================

    @Test
    @DisplayName("PWD-005: Correct password matches")
    void test005() {

        assertTrue(
                encoder.matches(
                        SAMPLE_PASSWORD,
                        sampleHash
                )
        );
    }

    @Test
    @DisplayName("PWD-006: Incorrect password does not match")
    void test006() {

        assertFalse(
                encoder.matches(
                        "IncorrectPassword123!",
                        sampleHash
                )
        );
    }

    @Test
    @DisplayName("PWD-007: BCrypt generates random salts")
    void test007() {

        String secondHash =
                encoder.encode(SAMPLE_PASSWORD);

        String firstSalt =
                sampleHash.substring(7, 29);

        String secondSalt =
                secondHash.substring(7, 29);

        assertNotEquals(firstSalt, secondSalt);
    }

    @Test
    @DisplayName("PWD-008: Independent hashes match the same password")
    void test008() {

        String secondHash =
                encoder.encode(SAMPLE_PASSWORD);

        assertNotEquals(sampleHash, secondHash);

        assertTrue(
                encoder.matches(
                        SAMPLE_PASSWORD,
                        sampleHash
                )
        );

        assertTrue(
                encoder.matches(
                        SAMPLE_PASSWORD,
                        secondHash
                )
        );
    }

    @Test
    @DisplayName("PWD-009: Password matching is case sensitive")
    void test009() {

        assertFalse(
                encoder.matches(
                        "examplePassword123!",
                        sampleHash
                )
        );
    }

    @Test
    @DisplayName("PWD-010: Password whitespace is preserved")
    void test010() {

        String original =
                "  ExamplePassword123!  ";

        String hash = encoder.encode(original);

        assertTrue(
                encoder.matches(original, hash)
        );

        assertFalse(
                encoder.matches(original.trim(), hash)
        );
    }

    // ==========================================
    // Unicode password support
    // ==========================================

    @Test
    @DisplayName("PWD-011: Tamil Unicode password support")
    void test011() {

        String original =
                "\u0B85".repeat(12);

        String hash = encoder.encode(original);

        assertTrue(
                encoder.matches(original, hash)
        );

        assertFalse(
                encoder.matches(
                        "\u0B86".repeat(12),
                        hash
                )
        );
    }

    @Test
    @DisplayName("PWD-012: Emoji password support")
    void test012() {

        String original =
                "\uD83D\uDE00".repeat(12);

        String hash = encoder.encode(original);

        assertTrue(
                encoder.matches(original, hash)
        );

        assertFalse(
                encoder.matches(
                        "\uD83D\uDE01".repeat(12),
                        hash
                )
        );
    }

    // ==========================================
    // BCrypt 72-byte boundaries
    // ==========================================

    @Test
    @DisplayName("PWD-013: BCrypt accepts 72 ASCII bytes")
    void test013() {

        String original = "a".repeat(72);

        assertEquals(
                72,
                original.getBytes(
                        StandardCharsets.UTF_8
                ).length
        );

        String hash = encoder.encode(original);

        assertTrue(
                encoder.matches(original, hash)
        );
    }

    @Test
    @DisplayName("PWD-014: BCrypt accepts 72 Tamil UTF-8 bytes")
    void test014() {

        String original =
                "\u0B85".repeat(24);

        assertEquals(
                72,
                original.getBytes(
                        StandardCharsets.UTF_8
                ).length
        );

        String hash = encoder.encode(original);

        assertTrue(
                encoder.matches(original, hash)
        );
    }

    @Test
    @DisplayName("PWD-015: BCrypt accepts 72 emoji UTF-8 bytes")
    void test015() {

        String original =
                "\uD83D\uDE00".repeat(18);

        assertEquals(
                72,
                original.getBytes(
                        StandardCharsets.UTF_8
                ).length
        );

        String hash = encoder.encode(original);

        assertTrue(
                encoder.matches(original, hash)
        );
    }

    @Test
    @DisplayName("PWD-016: Registration rejects passwords over 72 bytes")
    void test016() {

        RegisterRequest request =
                new RegisterRequest(
                        "John",
                        "Smith",
                        "student@example.com",
                        "a".repeat(73)
                );

        boolean invalidPassword =
                validator.validate(request)
                        .stream()
                        .anyMatch(violation ->
                                violation.getPropertyPath()
                                        .toString()
                                        .equals("password")
                        );

        assertTrue(invalidPassword);
    }

    @Test
    @DisplayName("PWD-017: Login rejects passwords over 72 bytes")
    void test017() {

        LoginRequest request =
                new LoginRequest(
                        "student@example.com",
                        "a".repeat(73)
                );

        boolean invalidPassword =
                validator.validate(request)
                        .stream()
                        .anyMatch(violation ->
                                violation.getPropertyPath()
                                        .toString()
                                        .equals("password")
                        );

        assertTrue(invalidPassword);
    }

    // ==========================================
    // Invalid hashes and password upgrades
    // ==========================================

    @Test
    @DisplayName("PWD-018: Malformed stored hash is rejected")
    void test018() {

        assertFalse(
                encoder.matches(
                        SAMPLE_PASSWORD,
                        "invalid-bcrypt-hash"
                )
        );
    }

    @Test
    @DisplayName("PWD-019: Current BCrypt strength requires no upgrade")
    void test019() {

        assertFalse(
                encoder.upgradeEncoding(sampleHash)
        );
    }

    @Test
    @DisplayName("PWD-020: Weaker BCrypt strength requires upgrade")
    void test020() {

        PasswordEncoder weakerEncoder =
                new BCryptPasswordEncoder(
                        BCryptPasswordEncoder.BCryptVersion.$2B,
                        10
                );

        String weakerHash =
                weakerEncoder.encode(SAMPLE_PASSWORD);

        assertTrue(
                encoder.matches(
                        SAMPLE_PASSWORD,
                        weakerHash
                )
        );

        assertTrue(
                encoder.upgradeEncoding(weakerHash)
        );
    }
}