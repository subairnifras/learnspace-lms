package com.learnspace.lms.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

/**
 * Routes authentication infrastructure failures to
 * the standardized authentication entry point.
 *
 * This filter is registered explicitly within the
 * Spring Security filter chain.
 */
public final class AuthenticationFailureRoutingFilter
        extends OncePerRequestFilter {

    private final JwtAuthenticationEntryPoint authenticationEntryPoint;

    public AuthenticationFailureRoutingFilter(
            JwtAuthenticationEntryPoint authenticationEntryPoint
    ) {

        this.authenticationEntryPoint = Objects.requireNonNull(
                authenticationEntryPoint,
                "Authentication entry point is required"
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        try {

            filterChain.doFilter(request, response);

        } catch (AuthenticationServiceException exception) {

            SecurityContextHolder.clearContext();

            if (response.isCommitted()) {
                throw exception;
            }

            authenticationEntryPoint.commence(
                    request,
                    response,
                    exception
            );
        }
    }
}