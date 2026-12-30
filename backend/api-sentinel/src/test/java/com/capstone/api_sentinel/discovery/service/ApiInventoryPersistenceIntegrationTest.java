
package com.capstone.api_sentinel.discovery.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ApiInventoryPersistenceIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private ApiInventoryService apiInventoryService;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldPersistAndUpdateApplicationEndpoints() {

        // 1. Create and save a test user.
        User user = new User(
                "Inventory Test User",
                "inventory-" + UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user = userRepository.save(user);

        // 2. Create and save a test application.
        Application application = new Application(
                "Inventory Integration Test",
                "https://example.com",
                user
        );

        application = applicationRepository.save(application);

        Long applicationId = application.getId();

        // 3. First discovery: two endpoints.
        List<DiscoveredEndpoint> firstDiscovery = List.of(
                new DiscoveredEndpoint(
                        "/api/products",
                        "GET",
                        "Get products",
                        "getProducts"
                ),
                new DiscoveredEndpoint(
                        "/api/orders",
                        "POST",
                        "Create order",
                        "createOrder"
                )
        );

        apiInventoryService.synchronizeEndpoints(
                application,
                firstDiscovery
        );

        // Force SQL execution and clear the persistence context.
        entityManager.flush();
        entityManager.clear();

        // 4. Reload actual database records.
        List<ApiEndpoint> firstResult =
                apiEndpointRepository.findByApplication_Id(applicationId);

        assertEquals(2, firstResult.size());

        ApiEndpoint productEndpoint = firstResult.stream()
                .filter(endpoint ->
                        endpoint.getPath().equals("/api/products"))
                .findFirst()
                .orElseThrow();

        ApiEndpoint orderEndpoint = firstResult.stream()
                .filter(endpoint ->
                        endpoint.getPath().equals("/api/orders"))
                .findFirst()
                .orElseThrow();

        LocalDateTime originalFirstDiscoveredAt =
                productEndpoint.getFirstDiscoveredAt();

        // Verify product endpoint.
        assertEquals(
                ApiEndpointStatus.ACTIVE,
                productEndpoint.getStatus()
        );

        assertEquals(
                BusinessPriority.HIGH,
                productEndpoint.getBusinessPriority()
        );

        assertEquals(
                "Core business operation detected.",
                productEndpoint.getPriorityExplanation()
        );

        // Verify order endpoint.
        assertEquals(
                BusinessPriority.HIGH,
                orderEndpoint.getBusinessPriority()
        );

        assertFalse(orderEndpoint.getPriorityExplanation().isBlank());

        // 5. Second discovery: products updated, orders missing,
        //    and a new users endpoint discovered.
        application = applicationRepository.findById(applicationId)
                .orElseThrow();

        List<DiscoveredEndpoint> secondDiscovery = List.of(
                new DiscoveredEndpoint(
                        "/api/products",
                        "GET",
                        "Updated product summary",
                        "getProducts"
                ),
                new DiscoveredEndpoint(
                        "/api/users",
                        "GET",
                        "Get users",
                        "getUsers"
                )
        );

        apiInventoryService.synchronizeEndpoints(
                application,
                secondDiscovery
        );

        // Force updates to PostgreSQL and clear cached entities.
        entityManager.flush();
        entityManager.clear();

        // 6. Verify records after rediscovery.
        List<ApiEndpoint> secondResult =
                apiEndpointRepository.findByApplication_Id(applicationId);

        assertEquals(3, secondResult.size());

        ApiEndpoint updatedProduct = secondResult.stream()
                .filter(endpoint ->
                        endpoint.getPath().equals("/api/products"))
                .findFirst()
                .orElseThrow();

        ApiEndpoint inactiveOrder = secondResult.stream()
                .filter(endpoint ->
                        endpoint.getPath().equals("/api/orders"))
                .findFirst()
                .orElseThrow();

        ApiEndpoint newUserEndpoint = secondResult.stream()
                .filter(endpoint ->
                        endpoint.getPath().equals("/api/users"))
                .findFirst()
                .orElseThrow();

        // Existing endpoint was updated, not duplicated.
        assertEquals(
                "Updated product summary",
                updatedProduct.getSummary()
        );

        assertEquals(
                ApiEndpointStatus.ACTIVE,
                updatedProduct.getStatus()
        );

        // First discovery timestamp must remain unchanged.
        assertEquals(
                originalFirstDiscoveredAt,
                updatedProduct.getFirstDiscoveredAt()
        );

        assertNotNull(updatedProduct.getLastDiscoveredAt());

        // Business priority must remain correctly persisted.
        assertEquals(
                BusinessPriority.HIGH,
                updatedProduct.getBusinessPriority()
        );

        assertFalse(updatedProduct.getPriorityExplanation().isBlank());

        // Missing endpoint must be retained as inactive.
        assertEquals(
                ApiEndpointStatus.INACTIVE,
                inactiveOrder.getStatus()
        );

        // Its previously calculated priority must be retained.
        assertEquals(
                BusinessPriority.HIGH,
                inactiveOrder.getBusinessPriority()
        );

        // Newly discovered endpoint must be inserted.
        assertEquals(
                ApiEndpointStatus.ACTIVE,
                newUserEndpoint.getStatus()
        );

        assertEquals(
                "GET",
                newUserEndpoint.getHttpMethod()
        );

        // Unknown business category defaults to MEDIUM.
        assertEquals(
                BusinessPriority.MEDIUM,
                newUserEndpoint.getBusinessPriority()
        );

        assertFalse(newUserEndpoint.getPriorityExplanation().isBlank());
    }
}
