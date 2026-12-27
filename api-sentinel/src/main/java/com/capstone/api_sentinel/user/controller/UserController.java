
package com.capstone.api_sentinel.user.controller;

import com.capstone.api_sentinel.auth.service.CurrentUserService;
import com.capstone.api_sentinel.common.dto.UserResponse;
import com.capstone.api_sentinel.user.dto.UserRegistrationRequest;
import com.capstone.api_sentinel.user.service.UserService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final CurrentUserService currentUserService;

    public UserController(
            UserService userService,
            CurrentUserService currentUserService) {
        this.userService = userService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id) {

        Long currentUserId = currentUserService.getCurrentUserId();

        if (!currentUserId.equals(id)
                && !currentUserService.isAdmin()) {

            throw new AccessDeniedException(
                    "You are not allowed to access this user."
            );
        }

        return ResponseEntity.ok(
                userService.getUserResponse(id)
        );
    }

    @PostMapping
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody UserRegistrationRequest request) {

        UserResponse response = userService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
