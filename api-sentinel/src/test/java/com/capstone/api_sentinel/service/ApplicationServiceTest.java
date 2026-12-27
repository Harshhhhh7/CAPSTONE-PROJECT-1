
package com.capstone.api_sentinel.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ApplicationServiceTest {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRegisterAuthorizedApplication() {

        // Create application owner
        User owner = new User(
                "Test Owner",
                "owner.service@example.com",
                "test-hash"
        );

        owner = userRepository.saveAndFlush(owner);

        // Simulate authenticated JWT user
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(owner.getId().toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .claim("role", "USER")
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(
                        jwt,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        // Register application
        Application application =
                applicationService.registerApplication(
                        "ShopEasy",
                        "https://api.shopeasy.example",
                        "Test e-commerce application",
                        true
                );

        // Verify result
        assertNotNull(application.getId());

        assertEquals("ShopEasy", application.getName());

        assertEquals(
                ApplicationStatus.ACTIVE,
                application.getStatus()
        );

        assertNotNull(application.getAuthorizationConfirmedAt());

        assertEquals(
                owner.getId(),
                application.getOwner().getId()
        );
    }

    @Test
    void shouldRejectApplicationWithoutAuthorization() {

        assertThrows(
                IllegalArgumentException.class,
                () -> applicationService.registerApplication(
                        "Unauthorized App",
                        "https://example.com",
                        "Test application",
                        false
                )
        );
    }
}
