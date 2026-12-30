
package com.capstone.api_sentinel.user.service;

import com.capstone.api_sentinel.common.dto.UserResponse;
import com.capstone.api_sentinel.common.exception.EmailAlreadyExistsException;
import com.capstone.api_sentinel.user.dto.UserRegistrationRequest;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.entity.UserRole;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceRegistrationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                passwordEncoder
        );
    }

    @Test
    void shouldRegisterUserWithEncodedPassword() {

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        " Rahul Sharma ",
                        " RAHUL@example.com ",
                        "StrongPassword123"
                );

        when(userRepository.existsByEmailIgnoreCase(
                "rahul@example.com"
        )).thenReturn(false);

        when(passwordEncoder.encode("StrongPassword123"))
                .thenReturn("encoded-test-hash");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals("Rahul Sharma", savedUser.getFullName());
        assertEquals("rahul@example.com", savedUser.getEmail());
        assertEquals("encoded-test-hash", savedUser.getPasswordHash());
        assertEquals(UserRole.USER, savedUser.getRole());

        assertEquals("Rahul Sharma", response.fullName());
        assertEquals("rahul@example.com", response.email());

        verify(passwordEncoder).encode("StrongPassword123");
    }

    @Test
    void shouldRejectDuplicateEmail() {

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        "Rahul Sharma",
                        "rahul@example.com",
                        "StrongPassword123"
                );

        when(userRepository.existsByEmailIgnoreCase(
                "rahul@example.com"
        )).thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> userService.registerUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }
}
