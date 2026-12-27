
package com.capstone.api_sentinel.discovery.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.network.OpenApiDocumentFetcher;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.discovery.security.TargetUrlValidator;
import com.capstone.api_sentinel.discovery.service.DiscoveryService;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class DiscoveryServicePersistenceIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private DiscoveryService discoveryService;

    @PersistenceContext
    private EntityManager entityManager;

    // Mock only the external URL validation and network fetching.
    @MockitoBean
    private TargetUrlValidator targetUrlValidator;

    @MockitoBean
    private OpenApiDocumentFetcher documentFetcher;

    // Avoid requiring an authenticated web user in this service-level test.
    @MockitoBean
    private ApplicationService applicationService;

    @Test
    void shouldDiscoverParseAndPersistEndpoints() throws Exception {

        // 1. Create a test user.
        User user = new User(
                "Discovery Integration User",
                "discovery-" + UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user = userRepository.save(user);

        // 2. Create an active, authorized application.
        String baseUrl = "https://api.example.com/";

        Application application = new Application(
                "Discovery Integration Test",
                baseUrl,
                user
        );

        application.setStatus(ApplicationStatus.ACTIVE);
        application.setAuthorizationConfirmedAt(LocalDateTime.now());

        application = applicationRepository.save(application);

        Long applicationId = application.getId();

        // 3. Configure the application lookup.
        when(applicationService.getApplicationById(applicationId))
                .thenReturn(application);

        // 4. Configure safe URL validation.
        URI baseUri = URI.create(baseUrl);

        URI openApiUri = URI.create(
                "https://api.example.com/v3/api-docs"
        );

        InetAddress publicAddress = InetAddress.getByAddress(
                new byte[]{93, (byte) 184, (byte) 216, 34}
        );

        List<InetAddress> validatedAddresses =
                List.of(publicAddress);

        when(targetUrlValidator.validateUrl(baseUrl))
                .thenReturn(baseUri);

        when(targetUrlValidator.validateDestination(openApiUri))
                .thenReturn(validatedAddresses);

        // 5. Supply a sample OpenAPI document.
        // The real OpenApiParser will process this JSON.
        String openApiJson = """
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
                    "/api/reports": {
                      "get": {
                        "summary": "Generate reports",
                        "operationId": "generateReports"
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

        when(documentFetcher.fetch(openApiUri, validatedAddresses))
                .thenReturn(openApiJson);

        // 6. Execute the real discovery workflow.
        var discoveredEndpoints =
                discoveryService.discover(applicationId);

        assertEquals(4, discoveredEndpoints.size());

        // 7. Force SQL execution and clear cached entities.
        entityManager.flush();
        entityManager.clear();

        // 8. Read actual records from PostgreSQL.
        List<ApiEndpoint> savedEndpoints =
                apiEndpointRepository.findByApplication_Id(applicationId);

        assertEquals(4, savedEndpoints.size());

        ApiEndpoint products = findEndpoint(
                savedEndpoints, "/api/products"
        );

        ApiEndpoint orders = findEndpoint(
                savedEndpoints, "/api/orders"
        );

        ApiEndpoint reports = findEndpoint(
                savedEndpoints, "/api/reports"
        );

        ApiEndpoint users = findEndpoint(
                savedEndpoints, "/api/users/{id}"
        );

        // 9. Verify API safety classification.
        assertEquals(ApiSafetyLevel.SAFE, products.getSafetyLevel());

        assertEquals(ApiSafetyLevel.CAUTION, orders.getSafetyLevel());

        assertEquals(ApiSafetyLevel.SAFE, reports.getSafetyLevel());

        assertEquals(ApiSafetyLevel.RESTRICTED, users.getSafetyLevel());

        // 10. Verify business priority classification.
        assertEquals(
                BusinessPriority.HIGH,
                products.getBusinessPriority()
        );

        assertEquals(
                BusinessPriority.HIGH,
                orders.getBusinessPriority()
        );

        assertEquals(
                BusinessPriority.LOW,
                reports.getBusinessPriority()
        );

        // 11. Verify explanations are persisted.
        assertFalse(products.getPriorityExplanation().isBlank());
        assertFalse(orders.getPriorityExplanation().isBlank());
        assertFalse(reports.getPriorityExplanation().isBlank());

        // 12. Verify endpoint metadata and timestamps.
        assertEquals("GET", products.getHttpMethod());
        assertEquals("Get products", products.getSummary());

        assertNotNull(products.getFirstDiscoveredAt());
        assertNotNull(products.getLastDiscoveredAt());

        assertNotNull(orders.getFirstDiscoveredAt());
        assertNotNull(reports.getFirstDiscoveredAt());
        assertNotNull(users.getFirstDiscoveredAt());

        // 13. Verify the external dependencies were used.
        verify(targetUrlValidator).validateUrl(baseUrl);

        verify(targetUrlValidator).validateDestination(openApiUri);

        verify(documentFetcher).fetch(
                openApiUri,
                validatedAddresses
        );
    }

    private ApiEndpoint findEndpoint(
            List<ApiEndpoint> endpoints,
            String path
    ) {
        return endpoints.stream()
                .filter(endpoint -> endpoint.getPath().equals(path))
                .findFirst()
                .orElseThrow(
                        () -> new AssertionError(
                                "Endpoint not found: " + path
                        )
                );
    }
}
