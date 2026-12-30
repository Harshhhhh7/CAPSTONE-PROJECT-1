
package com.capstone.api_sentinel.application.controller;

import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.entity.UserRole;
import com.capstone.api_sentinel.user.repository.UserRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Long ownerId;
    private Long otherUserId;
    private Long adminId;

    private static final String TEST_PASSWORD = "TestPassword@2026";

    @BeforeEach
    void setUp() {

        // Create application owner
        User owner = new User(
                "Integration Owner",
                "integration.owner@example.com",
                passwordEncoder.encode(TEST_PASSWORD)
        );

        owner = userRepository.saveAndFlush(owner);
        ownerId = owner.getId();

        // Create another normal user
        User otherUser = new User(
                "Integration Other User",
                "integration.other@example.com",
                passwordEncoder.encode(TEST_PASSWORD)
        );

        otherUser = userRepository.saveAndFlush(otherUser);
        otherUserId = otherUser.getId();

        // Create administrator
        User admin = new User(
                "Integration Admin",
                "integration.admin@example.com",
                passwordEncoder.encode(TEST_PASSWORD)
        );

        admin.setRole(UserRole.ADMIN);

        admin = userRepository.saveAndFlush(admin);
        adminId = admin.getId();
    }

    // Obtain a real JWT through the login endpoint
    private String login(String email) throws Exception {

        Map<String, String> loginRequest = Map.of(
                "email", email,
                "password", TEST_PASSWORD
        );

        MvcResult result = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(loginRequest))
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return "Bearer " + response.get("accessToken").asText();
    }

    // Register an application through the actual HTTP endpoint
    private Long registerApplication(String token) throws Exception {

        Map<String, Object> request = Map.of(
                "name", "Integration Test API",
                "baseUrl", "https://api.integration.example",
                "description", "Application created during integration testing",
                "authorizationConfirmed", true
        );

        MvcResult result = mockMvc.perform(
                        post("/api/v1/applications")
                                .header("Authorization", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return response.get("id").asLong();
    }

    @Test
    void shouldRejectApplicationRegistrationWithoutJwt() throws Exception {

        Map<String, Object> request = Map.of(
                "name", "Unauthorized API",
                "baseUrl", "https://api.unauthorized.example",
                "description", "Test application",
                "authorizationConfirmed", true
        );

        mockMvc.perform(
                        post("/api/v1/applications")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRegisterApplicationForAuthenticatedOwner() throws Exception {

        String token = login("integration.owner@example.com");

        Map<String, Object> request = Map.of(
                "name", "Shop API",
                "baseUrl", "https://api.shop.example",
                "description", "Shop application",
                "authorizationConfirmed", true
        );

        mockMvc.perform(
                        post("/api/v1/applications")
                                .header("Authorization", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Shop API"))
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldRejectRegistrationWithoutAuthorizationConfirmation() throws Exception {

        String token = login("integration.owner@example.com");

        Map<String, Object> request = Map.of(
                "name", "Unconfirmed API",
                "baseUrl", "https://api.unconfirmed.example",
                "description", "Test application",
                "authorizationConfirmed", false
        );

        mockMvc.perform(
                        post("/api/v1/applications")
                                .header("Authorization", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAllowOwnerToAccessOwnApplication() throws Exception {

        String token = login("integration.owner@example.com");

        Long applicationId = registerApplication(token);

        mockMvc.perform(
                        get("/api/v1/applications/{id}", applicationId)
                                .header("Authorization", token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(applicationId))
                .andExpect(jsonPath("$.ownerId").value(ownerId));
    }

    @Test
    void shouldRejectAccessToAnotherUsersApplication() throws Exception {

        String ownerToken = login("integration.owner@example.com");
        String otherToken = login("integration.other@example.com");

        Long applicationId = registerApplication(ownerToken);

        mockMvc.perform(
                        get("/api/v1/applications/{id}", applicationId)
                                .header("Authorization", otherToken)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowOwnerToListOwnApplications() throws Exception {

        String token = login("integration.owner@example.com");

        registerApplication(token);

        mockMvc.perform(
                        get("/api/v1/users/{userId}/applications", ownerId)
                                .header("Authorization", token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ownerId").value(ownerId));
    }

    @Test
    void shouldRejectListingAnotherUsersApplications() throws Exception {

        String ownerToken = login("integration.owner@example.com");
        String otherToken = login("integration.other@example.com");

        registerApplication(ownerToken);

        mockMvc.perform(
                        get("/api/v1/users/{userId}/applications", ownerId)
                                .header("Authorization", otherToken)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectNormalUserFromListingAllApplications() throws Exception {

        String token = login("integration.owner@example.com");

        mockMvc.perform(
                        get("/api/v1/applications")
                                .header("Authorization", token)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToListAllApplications() throws Exception {

        String ownerToken = login("integration.owner@example.com");
        String adminToken = login("integration.admin@example.com");

        registerApplication(ownerToken);

        mockMvc.perform(
                        get("/api/v1/applications")
                                .header("Authorization", adminToken)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)));    }
}
