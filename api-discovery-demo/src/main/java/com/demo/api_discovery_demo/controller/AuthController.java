
package com.demo.api_discovery_demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        LoginResponse response = new LoginResponse(
                "demo-access-token",
                "Bearer",
                "Login successful"
        );

        return ResponseEntity.ok(response);
    }

    public record LoginRequest(
            String email,
            String password
    ) {
    }

    public record LoginResponse(
            String accessToken,
            String tokenType,
            String message
    ) {
    }
}
