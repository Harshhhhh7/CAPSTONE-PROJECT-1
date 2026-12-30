
package com.capstone.api_sentinel.auth.controller;

import com.capstone.api_sentinel.auth.dto.LoginRequest;
import com.capstone.api_sentinel.auth.dto.LoginResponse;
import com.capstone.api_sentinel.auth.service.AuthService;
import com.capstone.api_sentinel.auth.service.JwtService;
import com.capstone.api_sentinel.user.entity.User;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final long expirationMs;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {

        this.authService = authService;
        this.jwtService = jwtService;
        this.expirationMs = expirationMs;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        User user = authService.authenticate(request);

        String token = jwtService.generateToken(user);

        LoginResponse response = new LoginResponse(
                token,
                "Bearer",
                expirationMs / 1000
        );

        return ResponseEntity.ok(response);
    }
}
