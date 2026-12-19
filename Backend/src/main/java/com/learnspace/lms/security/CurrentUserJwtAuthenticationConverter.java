package com.learnspace.lms.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class CurrentUserJwtAuthenticationConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String INVALID_ACCOUNT =
            "User account is unavailable";

    private final CustomUserDetailsService userDetailsService;

    public CurrentUserJwtAuthenticationConverter(
            CustomUserDetailsService userDetailsService
    ) {
        this.userDetailsService = Objects.requireNonNull(
                userDetailsService,
                "User details service is required"
        );
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {

        Objects.requireNonNull(jwt, "JWT is required");

        Long userId = extractUserId(jwt);

        CustomUserDetails principal;

        try {
            principal = userDetailsService.loadUserById(userId);

        } catch (UsernameNotFoundException exception) {
            throw new InvalidBearerTokenException(INVALID_ACCOUNT);

        } catch (org.springframework.dao.DataAccessException exception) {
            throw new org.springframework.security.authentication.AuthenticationServiceException(
                    "Authentication infrastructure failure",
                    exception
            );
        }

        try {

            if (!principal.isEnabled()
                    || !principal.isAccountNonLocked()
                    || !principal.isAccountNonExpired()
                    || !principal.isCredentialsNonExpired()) {

                throw new InvalidBearerTokenException(INVALID_ACCOUNT);
            }

            if (principal.getAuthorities().isEmpty()) {
                throw new InvalidBearerTokenException(INVALID_ACCOUNT);
            }

            return UsernamePasswordAuthenticationToken.authenticated(
                    principal,
                    null,
                    principal.getAuthorities()
            );

        } finally {
            principal.eraseCredentials();
        }
    }

    private Long extractUserId(Jwt jwt) {

        String subject = jwt.getSubject();

        if (subject == null || subject.isBlank()) {
            throw new InvalidBearerTokenException(
                    "Invalid token subject"
            );
        }

        try {

            long userId = Long.parseLong(subject);

            if (userId <= 0
                    || !Long.toString(userId).equals(subject)) {

                throw new InvalidBearerTokenException(
                        "Invalid token subject"
                );
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new InvalidBearerTokenException(
                    "Invalid token subject"
            );
        }
    }
}
