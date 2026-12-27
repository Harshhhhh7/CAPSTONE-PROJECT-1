
package com.capstone.api_sentinel.discovery.controller;

import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.network.OpenApiDocumentFetcher;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.discovery.security.TargetUrlValidator;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DiscoveryWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TargetUrlValidator targetUrlValidator;

    @MockitoBean
    private OpenApiDocumentFetcher documentFetcher;

    private static final String TEST_PASSWORD = "TestPassword@2026";

    private String ownerEmail;
    private String otherEmail;

    private static final String BASE_URL =
            "https://api.discovery-integration.example";

    private static final URI BASE_URI =
            URI.create(BASE_URL);

    private static final URI OPENAPI_URI =
            URI.create(BASE_URL + "/v3/api-docs");

    @BeforeEach
    void setUp() {

        String uniqueId = UUID.randomUUID().toString();

        ownerEmail = "discovery-owner-" + uniqueId + "@example.com";
        otherEmail = "discovery-other-" + uniqueId + "@example.com";

        User owner = new User(
                "Discovery Owner",
                ownerEmail,
                passwordEncoder.encode(TEST_PASSWORD)
        );

        User otherUser = new User(
                "Discovery Other User",
                otherEmail,
                passwordEncoder.encode(TEST_PASSWORD)
        );

        userRepository.saveAndFlush(owner);
        userRepository.saveAndFlush(otherUser);
    }

    private String login(String email) throws Exception {

        Map<String, String> request = Map.of(
                "email", email,
                "password", TEST_PASSWORD
        );

        MvcResult result = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return "Bearer " + response.get("accessToken").asText();
    }

    private Long registerApplication(String token) throws Exception {

        Map<String, Object> request = Map.of(
                "name", "Discovery Integration API",
                "baseUrl", BASE_URL,
                "description", "End-to-end discovery integration test",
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
    void shouldRegisterApplicationDiscoverAndPersistEndpoints()
            throws Exception {

        // 1. Authenticate as the application owner.
        String ownerToken = login(ownerEmail);

        // 2. Register application through the real controller.
        Long applicationId = registerApplication(ownerToken);

        // 3. Configure external URL validation.
        InetAddress publicAddress = InetAddress.getByAddress(
                new byte[]{93, (byte) 184, (byte) 216, 34}
        );

        List<InetAddress> validatedAddresses =
                List.of(publicAddress);

        when(targetUrlValidator.validateUrl(BASE_URL))
                .thenReturn(BASE_URI);

        when(targetUrlValidator.validateDestination(OPENAPI_URI))
                .thenReturn(validatedAddresses);

        // 4. Supply an OpenAPI document.
        String openApiJson = """
                {
                  "openapi": "3.0.0",
                  "info": {
                    "title": "Discovery Integration API",
                    "version": "1.0.0"
                  },
                  "paths": {
                    "/api/products": {
                      "get": {
                        "summary": "Get products",
                        "operationId": "getProducts"
                      }
                    },
                    "/api/orders": {
                      "post": {
                        "summary": "Create order",
                        "operationId": "createOrder"
                      }
                    },
                    "/api/users/{id}": {
                      "delete": {
                        "summary": "Delete user",
                        "operationId": "deleteUser"
                      }
                    }
                  }
                }
                """;

        when(documentFetcher.fetch(OPENAPI_URI, validatedAddresses))
                .thenReturn(openApiJson);

        // 5. Initiate discovery through the real controller.
        mockMvc.perform(
                        post("/api/v1/applications/{applicationId}/discovery",
                                applicationId)
                                .header("Authorization", ownerToken)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(applicationId))
                .andExpect(jsonPath("$.totalEndpoints").value(3))
                .andExpect(jsonPath("$.endpoints.length()").value(3));

        // 6. Verify actual PostgreSQL persistence.
        List<ApiEndpoint> endpoints =
                apiEndpointRepository.findByApplication_Id(applicationId);

        assertEquals(3, endpoints.size());

        ApiEndpoint products = findEndpoint(endpoints, "/api/products");
        ApiEndpoint orders = findEndpoint(endpoints, "/api/orders");
        ApiEndpoint users = findEndpoint(endpoints, "/api/users/{id}");

        // 7. Verify safety classification.
        assertEquals(ApiSafetyLevel.SAFE, products.getSafetyLevel());
        assertEquals(ApiSafetyLevel.CAUTION, orders.getSafetyLevel());
        assertEquals(ApiSafetyLevel.RESTRICTED, users.getSafetyLevel());

        // 8. Verify metadata persistence.
        assertEquals("GET", products.getHttpMethod());
        assertEquals("Get products", products.getSummary());
        assertNotNull(products.getFirstDiscoveredAt());
        assertNotNull(products.getLastDiscoveredAt());

        // 9. Verify the external network components were called.
        verify(targetUrlValidator).validateUrl(BASE_URL);
        verify(targetUrlValidator).validateDestination(OPENAPI_URI);
        verify(documentFetcher).fetch(OPENAPI_URI, validatedAddresses);
    }

    @Test
    void shouldRejectDiscoveryByAnotherUser() throws Exception {

        // 1. Owner registers the application.
        String ownerToken = login(ownerEmail);

        Long applicationId = registerApplication(ownerToken);

        // 2. Authenticate as a different user.
        String otherUserToken = login(otherEmail);

        // 3. Other user attempts discovery.
        mockMvc.perform(
                        post("/api/v1/applications/{applicationId}/discovery",
                                applicationId)
                                .header("Authorization", otherUserToken)
                )
                .andExpect(status().isForbidden());

        // 4. Verify discovery did not reach the network layer.
        verifyNoInteractions(targetUrlValidator, documentFetcher);

        // 5. Verify no endpoints were created.
        assertTrue(
                apiEndpointRepository
                        .findByApplication_Id(applicationId)
                        .isEmpty()
        );
    }

    private ApiEndpoint findEndpoint(
            List<ApiEndpoint> endpoints,
            String path
    ) {

        return endpoints.stream()
                .filter(endpoint -> endpoint.getPath().equals(path))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("Endpoint not found: " + path)
                );
    }

    @Test
    void shouldSynchronizeExistingEndpointsWithoutCreatingDuplicates()
            throws Exception {

        // 1. Authenticate and register an application.
        String ownerToken = login(ownerEmail);
        Long applicationId = registerApplication(ownerToken);

        // 2. Configure external URL validation.
        InetAddress publicAddress = InetAddress.getByAddress(
                new byte[]{93, (byte) 184, (byte) 216, 34}
        );

        List<InetAddress> validatedAddresses = List.of(publicAddress);

        when(targetUrlValidator.validateUrl(BASE_URL))
                .thenReturn(BASE_URI);

        when(targetUrlValidator.validateDestination(OPENAPI_URI))
                .thenReturn(validatedAddresses);

        // 3. First OpenAPI document: three endpoints.
        String firstDocument = """
            {
              "openapi": "3.0.0",
              "info": {
                "title": "Demo API",
                "version": "1.0.0"
              },
              "paths": {
                "/api/products": {
                  "get": {
                    "summary": "Get products",
                    "operationId": "getProducts"
                  }
                },
                "/api/orders": {
                  "post": {
                    "summary": "Create order",
                    "operationId": "createOrder"
                  }
                },
                "/api/users": {
                  "get": {
                    "summary": "Get users",
                    "operationId": "getUsers"
                  }
                }
              }
            }
            """;

        // 4. Second document: updated product endpoint and new report endpoint.
        // The orders and users endpoints are no longer present.
        String secondDocument = """
            {
              "openapi": "3.0.0",
              "info": {
                "title": "Demo API",
                "version": "1.1.0"
              },
              "paths": {
                "/api/products": {
                  "get": {
                    "summary": "Get all products",
                    "operationId": "getAllProducts"
                  }
                },
                "/api/reports": {
                  "get": {
                    "summary": "Get reports",
                    "operationId": "getReports"
                  }
                }
              }
            }
            """;

        when(documentFetcher.fetch(OPENAPI_URI, validatedAddresses))
                .thenReturn(firstDocument, secondDocument);

        String discoveryUrl =
                "/api/v1/applications/" + applicationId + "/discovery";

        // 5. Execute first discovery.
        mockMvc.perform(
                        post(discoveryUrl)
                                .header("Authorization", ownerToken)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEndpoints").value(3));

        List<ApiEndpoint> firstEndpoints =
                apiEndpointRepository.findByApplication_Id(applicationId);

        assertEquals(3, firstEndpoints.size());

        ApiEndpoint originalProducts =
                findEndpoint(firstEndpoints, "/api/products");

        Long originalProductId = originalProducts.getId();
        var originalFirstDiscoveredAt =
                originalProducts.getFirstDiscoveredAt();

        // 6. Execute second discovery.
        mockMvc.perform(
                        post(discoveryUrl)
                                .header("Authorization", ownerToken)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEndpoints").value(2));

        // 7. Verify that no duplicate records were created.
        List<ApiEndpoint> allEndpoints =
                apiEndpointRepository.findByApplication_Id(applicationId);

        assertEquals(4, allEndpoints.size());

        // 8. Verify that the existing product endpoint was updated.
        ApiEndpoint updatedProducts =
                findEndpoint(allEndpoints, "/api/products");

        assertEquals(originalProductId, updatedProducts.getId());

        assertEquals(
                originalFirstDiscoveredAt,
                updatedProducts.getFirstDiscoveredAt()
        );

        assertEquals(
                "Get all products",
                updatedProducts.getSummary()
        );

        // 9. Verify that the new endpoint was created.
        ApiEndpoint reports =
                findEndpoint(allEndpoints, "/api/reports");

        assertNotNull(reports.getId());
        assertEquals(ApiEndpointStatus.ACTIVE, reports.getStatus());

        // 10. Verify that removed endpoints became inactive.
        ApiEndpoint orders =
                findEndpoint(allEndpoints, "/api/orders");

        ApiEndpoint users =
                findEndpoint(allEndpoints, "/api/users");

        assertEquals(ApiEndpointStatus.INACTIVE, orders.getStatus());
        assertEquals(ApiEndpointStatus.INACTIVE, users.getStatus());

        // 11. Verify the active and inactive inventory counts.
        assertEquals(
                2,
                apiEndpointRepository
                        .findByApplication_IdAndStatus(
                                applicationId,
                                ApiEndpointStatus.ACTIVE
                        ).size()
        );

        assertEquals(
                2,
                apiEndpointRepository
                        .findByApplication_IdAndStatus(
                                applicationId,
                                ApiEndpointStatus.INACTIVE
                        ).size()
        );

        verify(documentFetcher, times(2))
                .fetch(OPENAPI_URI, validatedAddresses);
    }

}
