
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.discovery.service.ApiInventoryService;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;

import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class MonitoringPersistenceIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private MonitoringResultRepository monitoringResultRepository;

    @Autowired
    private ApiInventoryService apiInventoryService;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldPersistAndRetrieveMonitoringHistory() throws InterruptedException {

        // 1. Create a test user.
        User user = new User(
                "Monitoring Test User",
                "monitor-" + UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user = userRepository.save(user);

        // 2. Create a test application.
        Application application = new Application(
                "Monitoring Integration Test",
                "https://example.com",
                user
        );

        application = applicationRepository.save(application);

        Long applicationId = application.getId();

        // 3. Create an endpoint through the existing inventory service.
        List<DiscoveredEndpoint> discoveredEndpoints = List.of(
                new DiscoveredEndpoint(
                        "/api/health",
                        "GET",
                        "Health check",
                        "healthCheck"
                )
        );

        apiInventoryService.synchronizeEndpoints(
                application,
                discoveredEndpoints
        );

        entityManager.flush();
        entityManager.clear();

        // 4. Reload the endpoint from PostgreSQL.
        ApiEndpoint endpoint = apiEndpointRepository
                .findByApplication_Id(applicationId)
                .stream()
                .filter(item -> item.getPath().equals("/api/health"))
                .findFirst()
                .orElseThrow();

        Long endpointId = endpoint.getId();

        // 5. Save a successful monitoring result.
        MonitoringResult successResult = MonitoringResult.create(
                endpoint,
                MonitoringStatus.SUCCESS,
                200,
                120L,
                null
        );

        monitoringResultRepository.save(successResult);

        entityManager.flush();
        entityManager.clear();

        // Ensure the next record has a later timestamp.
        Thread.sleep(20);

        // 6. Reload the endpoint and save a failed monitoring result.
        endpoint = apiEndpointRepository.findById(endpointId)
                .orElseThrow();

        MonitoringResult errorResult = MonitoringResult.create(
                endpoint,
                MonitoringStatus.HTTP_ERROR,
                500,
                250L,
                "Endpoint returned HTTP status 500"
        );

        monitoringResultRepository.save(errorResult);

        entityManager.flush();
        entityManager.clear();

        // 7. Verify the latest 20 monitoring attempts.
        List<MonitoringResult> latestResults =
                monitoringResultRepository
                        .findTop20ByEndpoint_IdOrderByCheckedAtDesc(
                                endpointId
                        );

        assertEquals(2, latestResults.size());

        assertEquals(
                MonitoringStatus.HTTP_ERROR,
                latestResults.get(0).getStatus()
        );

        assertEquals(500, latestResults.get(0).getHttpStatusCode());
        assertEquals(250L, latestResults.get(0).getResponseTimeMs());

        assertEquals(
                MonitoringStatus.SUCCESS,
                latestResults.get(1).getStatus()
        );

        assertEquals(200, latestResults.get(1).getHttpStatusCode());
        assertEquals(120L, latestResults.get(1).getResponseTimeMs());

        // 8. Verify complete monitoring history.
        List<MonitoringResult> history =
                monitoringResultRepository
                        .findByEndpoint_IdOrderByCheckedAtDesc(endpointId);

        assertEquals(2, history.size());

        assertNotNull(history.get(0).getId());
        assertNotNull(history.get(0).getCheckedAt());
        assertNotNull(history.get(1).getCheckedAt());

        assertEquals(
                "Endpoint returned HTTP status 500",
                history.get(0).getErrorMessage()
        );
    }
}
