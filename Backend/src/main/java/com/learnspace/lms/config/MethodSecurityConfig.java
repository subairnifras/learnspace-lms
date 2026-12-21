package com.learnspace.lms.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Enables method-level authorization for LearnSpace LMS.
 *
 * Supports role-based and resource-level authorization
 * using Spring Security method annotations.
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity(
        prePostEnabled = true,
        securedEnabled = false,
        jsr250Enabled = false
)
public class MethodSecurityConfig {
}