
package com.capstone.api_sentinel.risk.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.discovery.service.ApiInventoryService;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;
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
class RiskAssessmentPersistenceIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private RiskAssessmentRepository riskAssessmentRepository;

    @Autowired
    private ApiInventoryService apiInventoryService;

    @Autowired
    private RiskAssessmentService riskAssessmentService;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void shouldPersistProvisionalAndAssessedRiskHistory() throws InterruptedException {

        // 1. Create and save a test user.
        User user = new User(
                "Risk Test User",
                "risk-" + UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user = userRepository.save(user);

        // 2. Create and save a test application.
        Application application = new Application(
                "Risk Integration Test",
                "https://example.com",
                user
        );

        application = applicationRepository.save(application);

        Long applicationId = application.getId();

        // 3. Create an API endpoint through the existing inventory service.
        List<DiscoveredEndpoint> discoveredEndpoints = List.of(
                new DiscoveredEndpoint(
                        "/api/products",
                        "GET",
                        "Get products",
                        "getProducts"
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
                .filter(item -> item.getPath().equals("/api/products"))
                .findFirst()
                .orElseThrow();

        Long endpointId = endpoint.getId();

        // 5. Create a provisional assessment with only 3 checks.
        MonitoringStatistics provisionalStatistics =
                new MonitoringStatistics(
                        3,
                        1,
                        500,
                        1,
                        0,
                        0
                );

        RiskAssessment provisionalAssessment =
                riskAssessmentService.assess(
                        endpoint,
                        provisionalStatistics
                );

        entityManager.flush();
        entityManager.clear();

        // 6. Verify the provisional record from PostgreSQL.
        RiskAssessment persistedProvisional =
                riskAssessmentRepository
                        .findTopByEndpoint_IdOrderByAssessedAtDesc(endpointId)
                        .orElseThrow();

        assertEquals(
                RiskAssessmentStatus.PROVISIONAL,
                persistedProvisional.getStatus()
        );

        assertNull(persistedProvisional.getRiskLevel());
        assertNull(persistedProvisional.getTotalScore());
        assertNull(persistedProvisional.getReliabilityScore());
        assertNull(persistedProvisional.getSecurityScore());

        assertEquals(
                3,
                persistedProvisional.getMonitoringChecksConsidered()
        );

        // Ensure the next assessment has a later timestamp.
        Thread.sleep(20);

        // 7. Reload the endpoint and create an assessed result.
        endpoint = apiEndpointRepository.findById(endpointId)
                .orElseThrow();

        MonitoringStatistics assessedStatistics =
                new MonitoringStatistics(
                        10,
                        3,
                        2500,
                        4,
                        3,
                        5
                );

        RiskAssessment assessedResult =
                riskAssessmentService.assess(
                        endpoint,
                        assessedStatistics
                );

        entityManager.flush();
        entityManager.clear();

        // 8. Verify the assessed record from PostgreSQL.
        RiskAssessment latestAssessment =
                riskAssessmentRepository
                        .findTopByEndpoint_IdOrderByAssessedAtDesc(endpointId)
                        .orElseThrow();

        assertEquals(
                RiskAssessmentStatus.ASSESSED,
                latestAssessment.getStatus()
        );

        assertEquals(50, latestAssessment.getReliabilityScore());
        assertEquals(15, latestAssessment.getSecurityScore());
        assertEquals(65, latestAssessment.getTotalScore());
        assertEquals(RiskLevel.HIGH, latestAssessment.getRiskLevel());

        assertEquals(
                10,
                latestAssessment.getMonitoringChecksConsidered()
        );

        // 9. Verify that both assessments are preserved as history.
        List<RiskAssessment> history =
                riskAssessmentRepository
                        .findByEndpoint_IdOrderByAssessedAtDesc(endpointId);

        assertEquals(2, history.size());

        assertEquals(
                RiskAssessmentStatus.ASSESSED,
                history.get(0).getStatus()
        );

        assertEquals(
                RiskAssessmentStatus.PROVISIONAL,
                history.get(1).getStatus()
        );

        assertEquals(
                latestAssessment.getId(),
                history.get(0).getId()
        );
    }
}
