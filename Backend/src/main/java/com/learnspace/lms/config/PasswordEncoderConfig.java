package com.learnspace.lms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Password encoding configuration for LearnSpace LMS.
 *
 * Uses BCrypt with a configurable implementation-level
 * work factor and automatically generated random salts.
 */
@Configuration(proxyBeanMethods = false)
public class PasswordEncoderConfig {

    /**
     * BCrypt work factor used for password hashing.
     */
    private static final int BCRYPT_STRENGTH = 12;

    /**
     * Provides the application-wide password encoder.
     *
     * Passwords must be validated against the LearnSpace
     * password policy before encoding.
     *
     * @return BCrypt password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(
                BCryptPasswordEncoder.BCryptVersion.$2B,
                BCRYPT_STRENGTH
        );
    }
}