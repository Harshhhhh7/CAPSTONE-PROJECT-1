
package com.capstone.api_sentinel.auth.service;

import com.capstone.api_sentinel.auth.dto.LoginRequest;
import com.capstone.api_sentinel.auth.exception.InvalidCredentialsException;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.service.UserService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserService userService,
            PasswordEncoder passwordEncoder) {

        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    public User authenticate(LoginRequest request) {

        String normalizedEmail = request.email().trim();

        User user = userService.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid email or password."
                        )
                );

        if (!user.isEnabled()) {
            throw new InvalidCredentialsException(
                    "Invalid email or password."
            );
        }

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            throw new InvalidCredentialsException(
                    "Invalid email or password."
            );
        }

        return user;
    }
}
