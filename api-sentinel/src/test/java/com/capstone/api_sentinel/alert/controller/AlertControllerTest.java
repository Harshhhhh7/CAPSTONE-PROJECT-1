
package com.capstone.api_sentinel.alert.controller;

import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.entity.AlertType;
import com.capstone.api_sentinel.alert.repository.AlertRepository;
import com.capstone.api_sentinel.alert.service.AlertService;
import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;
import com.capstone.api_sentinel.user.entity.UserRole;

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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private AlertService alertService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Long ownerId;
    private Long otherUserId;

    private static final String TEST_PASSWORD = "TestPassword@2026";

    @BeforeEach
    void setUp() {

        User owner = new User(
                "Alert Test Owner",
                "alert.owner@example.com",
                passwordEncoder.encode(TEST_PASSWORD)
        );

        owner = userRepository.saveAndFlush(owner);
        ownerId = owner.getId();

        User otherUser = new User(
                "Alert Test Other User",
                "alert.other@example.com",
                passwordEncoder.encode(TEST_PASSWORD)
        );

        otherUser = userRepository.saveAndFlush(otherUser);
        otherUserId = otherUser.getId();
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
                "name", "Alert Test API " + System.nanoTime(),
                "baseUrl", "https://api.alert-test.example",
                "description", "Application created for alert integration testing",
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

    // Create a real incident and its corresponding alert for a user
    private Alert createAlertForUser(String email) throws Exception {

        String token = login(email);

        Long applicationId = registerApplication(token);

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow();

        ApiEndpoint endpoint = new ApiEndpoint(
                application,
                "/health",
                "GET",
                "Health endpoint",
                "getHealth"
        );

        endpoint = apiEndpointRepository.saveAndFlush(endpoint);

        Incident incident = new Incident(
                application,
                endpoint,
                IncidentType.AVAILABILITY,
                IncidentSeverity.HIGH,
                "API unavailable",
                "Repeated monitoring failures detected."
        );

        incident = incidentRepository.saveAndFlush(incident);

        return alertService.createAlertForIncident(
                incident,
                AlertType.INCIDENT_DETECTED,
                "API unavailable",
                "The monitored endpoint has experienced repeated failures."
        );
    }

    @Test
    void shouldRejectAlertAccessWithoutJwt() throws Exception {

        mockMvc.perform(get("/api/v1/alerts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnOnlyCurrentUsersAlerts() throws Exception {

        Alert ownerAlert = createAlertForUser("alert.owner@example.com");

        createAlertForUser("alert.other@example.com");

        String ownerToken = login("alert.owner@example.com");

        mockMvc.perform(
                        get("/api/v1/alerts")
                                .header("Authorization", ownerToken)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ownerAlert.getId()))
                .andExpect(jsonPath("$[0].title").value("API unavailable"));
    }

    @Test
    void shouldReturnOnlyUnreadAlerts() throws Exception {

        Alert firstAlert = createAlertForUser("alert.owner@example.com");

        Alert secondAlert = createAlertForUser("alert.owner@example.com");

        firstAlert.markAsRead();
        alertRepository.saveAndFlush(firstAlert);

        String token = login("alert.owner@example.com");

        mockMvc.perform(
                        get("/api/v1/alerts/unread")
                                .header("Authorization", token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(secondAlert.getId()))
                .andExpect(jsonPath("$[0].read").value(false));
    }

    @Test
    void shouldReturnCorrectUnreadAlertCount() throws Exception {

        Alert firstAlert = createAlertForUser("alert.owner@example.com");

        createAlertForUser("alert.owner@example.com");

        firstAlert.markAsRead();
        alertRepository.saveAndFlush(firstAlert);

        String token = login("alert.owner@example.com");

        mockMvc.perform(
                        get("/api/v1/alerts/unread/count")
                                .header("Authorization", token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));
    }

    @Test
    void shouldAllowUserToMarkOwnAlertAsRead() throws Exception {

        Alert alert = createAlertForUser("alert.owner@example.com");

        String token = login("alert.owner@example.com");

        mockMvc.perform(
                        patch("/api/v1/alerts/{alertId}/read", alert.getId())
                                .header("Authorization", token)
                )
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        get("/api/v1/alerts")
                                .header("Authorization", token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].read").value(true));

        mockMvc.perform(
                        get("/api/v1/alerts/unread/count")
                                .header("Authorization", token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    void shouldNotAllowUserToMarkAnotherUsersAlertAsRead() throws Exception {

        Alert ownerAlert = createAlertForUser("alert.owner@example.com");

        String otherUserToken = login("alert.other@example.com");

        mockMvc.perform(
                        patch("/api/v1/alerts/{alertId}/read", ownerAlert.getId())
                                .header("Authorization", otherUserToken)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundForNonExistingAlert() throws Exception {

        String token = login("alert.owner@example.com");

        mockMvc.perform(
                        patch("/api/v1/alerts/{alertId}/read", 999999L)
                                .header("Authorization", token)
                )
                .andExpect(status().isNotFound());
    }
}
