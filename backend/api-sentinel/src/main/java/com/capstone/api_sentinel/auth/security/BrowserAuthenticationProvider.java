
package com.capstone.api_sentinel.auth.security;

import com.capstone.api_sentinel.auth.dto.LoginRequest;
import com.capstone.api_sentinel.auth.exception.InvalidCredentialsException;
import com.capstone.api_sentinel.auth.service.AuthService;
import com.capstone.api_sentinel.user.entity.User;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BrowserAuthenticationProvider implements AuthenticationProvider {

    private final AuthService authService;

    public BrowserAuthenticationProvider(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Authentication authenticate(Authentication authentication)
            throws AuthenticationException {

        String email = authentication.getName();

        String password = authentication.getCredentials() == null
                ? ""
                : authentication.getCredentials().toString();

        try {

            User user = authService.authenticate(
                    new LoginRequest(email, password)
            );

            return new UsernamePasswordAuthenticationToken(
                    user.getEmail(),
                    null,
                    List.of(
                            new SimpleGrantedAuthority(
                                    "ROLE_" + user.getRole().name()
                            )
                    )
            );

        } catch (InvalidCredentialsException exception) {

            throw new BadCredentialsException(
                    "Invalid email or password."
            );
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {

        return UsernamePasswordAuthenticationToken.class
                .isAssignableFrom(authentication);
    }
}
