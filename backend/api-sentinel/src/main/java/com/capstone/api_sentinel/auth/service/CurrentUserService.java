
package com.capstone.api_sentinel.auth.service;

import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new IllegalStateException(
                    "No authenticated user found."
            );
        }

        Object principal = authentication.getPrincipal();

        // Case 1: REST API JWT authentication
        if (principal instanceof Jwt jwt) {
            return Long.valueOf(jwt.getSubject());
        }

        // Case 2: Browser session authentication
        if (principal instanceof String email) {

            User user = userRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Authenticated browser user not found."
                            )
                    );

            return user.getId();
        }

        throw new IllegalStateException(
                "Unsupported authentication principal type."
        );
    }

    public boolean isAdmin() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                );
    }
}
