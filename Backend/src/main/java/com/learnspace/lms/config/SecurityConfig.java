package com.learnspace.lms.config;

import com.learnspace.lms.security.CurrentUserJwtAuthenticationConverter;
import com.learnspace.lms.security.JwtAuthenticationEntryPoint;
import com.learnspace.lms.security.CustomAccessDeniedHandler;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    private static final String COURSES = "/api/v1/courses";
    private static final String COURSE = COURSES + "/{courseId}";
    private static final String ASSIGNMENTS = COURSE + "/assignments";
    private static final String ASSIGNMENT = ASSIGNMENTS + "/{assignmentId}";
    private static final String COURSE_PROGRESS = COURSE + "/progress";
    private static final String LESSON_PROGRESS = "/api/v1/lessons/{lessonId}/progress";
    private static final String ENROLLMENTS = "/api/v1/enrollments";
    private static final String ENROLLMENT = ENROLLMENTS + "/{enrollmentId}";
    private static final String MODULES = COURSE + "/modules";
    private static final String MODULE = MODULES + "/{moduleId}";
    private static final String LESSONS = MODULE + "/lessons";
    private static final String LESSON = LESSONS + "/{lessonId}";

    private final String allowedOrigins;

    public SecurityConfig(
            @Value("${learnspace.security.cors.allowed-origins}")
            String allowedOrigins
    ) {
        this.allowedOrigins = allowedOrigins;
    }

    /**
     * Main Spring Security filter chain.
     *
     * Uses stateless JWT authentication with
     * database-backed account and authority verification.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CurrentUserJwtAuthenticationConverter jwtConverter,
            JwtAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler
    ) throws Exception {

        http
                // Configure CORS.
                .cors(cors ->
                        cors.configurationSource(
                                corsConfigurationSource()
                        )
                )

                // Disable CSRF for stateless bearer-token authentication.
                .csrf(csrf -> csrf.disable())

                // Do not create HTTP sessions.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Disable unused authentication mechanisms.
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())

                // Configure endpoint authorization.
                .authorizeHttpRequests(auth -> auth

                        // Allow CORS preflight requests.
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Public student registration and login.
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login"
                        ).permitAll()

                        // Public health and application information.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/info"
                        ).permitAll()

                        // Authenticated user information.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/auth/me"
                        ).authenticated()

                        .requestMatchers(HttpMethod.GET, ASSIGNMENTS, ASSIGNMENT)
                                .hasAnyRole("STUDENT", "INSTRUCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, ASSIGNMENTS, ASSIGNMENT + "/publish",
                                ASSIGNMENT + "/unpublish").hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.PATCH, ASSIGNMENT).hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, ASSIGNMENT).hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/assignments/my", "/api/v1/assignments/upcoming")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/assignments").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, LESSON_PROGRESS + "/access").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.PUT, LESSON_PROGRESS + "/complete",
                                LESSON_PROGRESS + "/incomplete").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, LESSON_PROGRESS, COURSE_PROGRESS,
                                COURSE_PROGRESS + "/lessons", COURSE_PROGRESS + "/resume",
                                "/api/v1/progress/my").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, COURSE_PROGRESS + "/students")
                                .hasAnyRole("INSTRUCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/progress").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, ENROLLMENTS + "/my", COURSE + "/enrollment")
                                .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, ENROLLMENT)
                                .hasAnyRole("STUDENT", "INSTRUCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, COURSE + "/enrollments")
                                .hasAnyRole("INSTRUCTOR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/enrollments").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, COURSE + "/enroll", ENROLLMENT + "/cancel",
                                ENROLLMENT + "/reactivate").hasRole("STUDENT")

                        // Literal listings must precede the course identifier pattern.
                        .requestMatchers(HttpMethod.GET, COURSES + "/my").hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.GET, COURSES + "/enrolled").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/courses").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, COURSES, COURSE, MODULES, MODULE, LESSONS, LESSON)
                            .hasAnyRole("ADMIN", "INSTRUCTOR", "STUDENT")
                        .requestMatchers(HttpMethod.POST, COURSES, COURSE + "/publish",
                                COURSE + "/archive", MODULES, LESSONS,
                                LESSON + "/publish", LESSON + "/unpublish").hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.PATCH, COURSE, MODULE, LESSON).hasRole("INSTRUCTOR")
                        .requestMatchers(HttpMethod.DELETE, COURSE, MODULE, LESSON).hasRole("INSTRUCTOR")

                        // Deny endpoints without explicit authorization.
                        .anyRequest().denyAll()
                )

                // Configure database-backed JWT authentication.
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                .addFilterBefore(
                        new com.learnspace.lms.security.AuthenticationFailureRoutingFilter(
                                authenticationEntryPoint
                        ),
                        org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(jwtConverter)
                        )
                );

        return http.build();
    }

    /**
     * CORS configuration for the React frontend.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isBlank())
                        .toList()
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept"
                )
        );

        configuration.setExposedHeaders(
                List.of("Authorization", "Location")
        );

        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }
}
