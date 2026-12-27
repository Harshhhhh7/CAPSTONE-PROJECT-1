
package com.capstone.api_sentinel.controller;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private User owner;
    private Application application;

    @BeforeEach
    void setUp() {

        owner = new User(
                "Test Owner",
                "controller.test@example.com",
                "test-hash"
        );

        owner = userRepository.saveAndFlush(owner);

        application = new Application(
                "ShopEasy",
                "https://api.shopeasy.example",
                owner
        );

        applicationRepository.saveAndFlush(application);
    }

    // Generates a real JWT for the test user.
    private String generateAccessToken(Long userId) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("role", "USER")
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    void shouldGetUserById() throws Exception {

        String token = generateAccessToken(owner.getId());

        mockMvc.perform(
                        get("/api/v1/users/" + owner.getId())
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Test Owner"))
                .andExpect(jsonPath("$.email")
                        .value("controller.test@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void shouldGetApplicationById() throws Exception {

        String token = generateAccessToken(owner.getId());

        mockMvc.perform(
                        get("/api/v1/applications/" + application.getId())
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("ShopEasy"))
                .andExpect(jsonPath("$.ownerName").value("Test Owner"));
    }

    @Test
    void shouldGetApplicationsByOwner() throws Exception {

        String token = generateAccessToken(owner.getId());

        mockMvc.perform(
                        get("/api/v1/users/" + owner.getId() + "/applications")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("ShopEasy"));
    }

    @Test
    void shouldReturn403WhenUserDoesNotExist() throws Exception {

        String token = generateAccessToken(owner.getId());

        mockMvc.perform(
                        get("/api/v1/users/999999")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        String requestBody = """
                {
                    "fullName": "Rahul Sharma",
                    "email": "rahul@example.com",
                    "password": "StrongPassword123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Rahul Sharma"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void shouldRejectInvalidEmail() throws Exception {

        String requestBody = """
                {
                    "fullName": "Rahul Sharma",
                    "email": "invalid-email",
                    "password": "StrongPassword123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void shouldRejectShortPassword() throws Exception {

        String requestBody = """
                {
                    "fullName": "Rahul Sharma",
                    "email": "short.password@example.com",
                    "password": "123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        String requestBody = """
                {
                    "fullName": "Rahul Sharma",
                    "email": "duplicate@example.com",
                    "password": "StrongPassword123"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void shouldNotExposePasswordHash() throws Exception {

        String uniqueEmail = "security.test."
                + UUID.randomUUID()
                + "@example.com";

        String requestBody = """
                {
                    "fullName": "Test Security",
                    "email": "%s",
                    "password": "StrongPassword123"
                }
                """.formatted(uniqueEmail);

        mockMvc.perform(
                        post("/api/v1/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
