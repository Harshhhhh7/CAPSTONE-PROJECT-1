
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.alert.entity.Alert;
import com.capstone.api_sentinel.alert.entity.AlertType;
import com.capstone.api_sentinel.alert.repository.AlertRepository;
import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import com.capstone.api_sentinel.incident.repository.IncidentAnalysisRepository;
import com.capstone.api_sentinel.incident.repository.IncidentEvidenceRepository;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.network.EndpointHealthChecker;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class MonitoringWorkflowIntegrationTest {

    @Autowired
    private MonitoringService monitoringService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private MonitoringResultRepository monitoringResultRepository;

    @Autowired
    private IncidentRepository incidentRepository;

    @Autowired
    private IncidentEvidenceRepository incidentEvidenceRepository;

    @Autowired
    private IncidentAnalysisRepository incidentAnalysisRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Only the external HTTP operation is mocked.
    @MockitoBean
    private EndpointHealthChecker healthChecker;

    @Test
    void shouldCompleteMonitoringIncidentAndRecoveryWorkflow() {

        // --------------------------------------------
        // 1. Create an application owner
        // --------------------------------------------

        User owner = new User(
                "Workflow Test Owner",
                "workflow.owner@example.com",
                passwordEncoder.encode("TestPassword@2026")
        );

        owner = userRepository.saveAndFlush(owner);

        // --------------------------------------------
        // 2. Create an authorized active application
        // --------------------------------------------

        Application application = new Application(
                "Workflow Integration API",
                "https://api.workflow.example",
                owner
        );

        application.setStatus(ApplicationStatus.ACTIVE);

        application.setAuthorizationConfirmedAt(
                LocalDateTime.now()
        );

        application = applicationRepository.saveAndFlush(application);

        // --------------------------------------------
        // 3. Create an eligible API endpoint
        // --------------------------------------------

        ApiEndpoint endpoint = new ApiEndpoint(
                application,
                "/health",
                "GET",
                "Health endpoint",
                "getHealth"
        );

        endpoint.updateSafetyLevel(ApiSafetyLevel.SAFE);

        endpoint.updateBusinessPriority(
                BusinessPriority.CRITICAL,
                "Critical endpoint used for workflow testing."
        );

        endpoint = apiEndpointRepository.saveAndFlush(endpoint);

        Long ownerId = owner.getId();
        Long endpointId = endpoint.getId();

        // --------------------------------------------
        // 4. Simulate three failures followed by
        //    three successful health checks
        // --------------------------------------------

        AtomicInteger checkCounter = new AtomicInteger();

        when(healthChecker.check(any(URI.class), eq("GET")))
                .thenAnswer(invocation -> {

                    int checkNumber = checkCounter.incrementAndGet();

                    if (checkNumber <= 3) {

                        return new EndpointHealthChecker.HealthCheckOutcome(
                                MonitoringStatus.TIMEOUT,
                                null,
                                5000L,
                                "Simulated timeout"
                        );
                    }

                    return new EndpointHealthChecker.HealthCheckOutcome(
                            MonitoringStatus.SUCCESS,
                            200,
                            120L,
                            null
                    );
                });

        // --------------------------------------------
        // 5. Execute three failed monitoring checks
        // --------------------------------------------

        for (int i = 0; i < 3; i++) {

            monitoringService.monitorApplicationForScheduler(
                    application
            );
        }

        assertEquals(3, checkCounter.get());

        assertEquals(
                3,
                monitoringResultRepository
                        .findByEndpoint_IdOrderByCheckedAtDesc(endpointId)
                        .size()
        );

        // --------------------------------------------
        // 6. Verify incident creation
        // --------------------------------------------

        List<Incident> incidents =
                incidentRepository
                        .findByEndpoint_IdOrderByDetectedAtDesc(endpointId);

        // Three timeouts can trigger availability
        // and performance incidents.
        assertEquals(2, incidents.size());

        Incident availabilityIncident = incidents.stream()
                .filter(incident ->
                        incident.getIncidentType() == IncidentType.AVAILABILITY
                )
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("Availability incident was not created")
                );

        Incident performanceIncident = incidents.stream()
                .filter(incident ->
                        incident.getIncidentType() == IncidentType.PERFORMANCE
                )
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("Performance incident was not created")
                );

        assertEquals(
                IncidentStatus.OPEN,
                availabilityIncident.getStatus()
        );

        assertEquals(
                IncidentStatus.OPEN,
                performanceIncident.getStatus()
        );

        assertEquals(1, availabilityIncident.getOccurrenceCount());
        assertEquals(1, performanceIncident.getOccurrenceCount());

        // --------------------------------------------
        // 7. Verify availability incident evidence
        //    and analysis
        // --------------------------------------------

        assertFalse(
                incidentEvidenceRepository
                        .findByIncident_IdOrderByRecordedAtAsc(
                                availabilityIncident.getId()
                        )
                        .isEmpty()
        );

        assertTrue(
                incidentAnalysisRepository
                        .findByIncident_Id(availabilityIncident.getId())
                        .isPresent()
        );

        // --------------------------------------------
        // 8. Verify detection alerts
        // --------------------------------------------

        List<Alert> detectionAlerts =
                alertRepository
                        .findByRecipient_IdOrderByCreatedAtDesc(ownerId);

        assertEquals(2, detectionAlerts.size());

        assertEquals(
                2,
                detectionAlerts.stream()
                        .filter(alert ->
                                alert.getAlertType()
                                        == AlertType.INCIDENT_DETECTED
                        )
                        .count()
        );

        // --------------------------------------------
        // 9. Execute three successful checks
        // --------------------------------------------

        for (int i = 0; i < 3; i++) {

            monitoringService.monitorApplicationForScheduler(
                    application
            );
        }

        assertEquals(6, checkCounter.get());

        // --------------------------------------------
        // 10. Reload incidents after monitoring
        // --------------------------------------------

        Incident recoveredAvailability =
                incidentRepository.findById(availabilityIncident.getId())
                        .orElseThrow();

        Incident recoveredPerformance =
                incidentRepository.findById(performanceIncident.getId())
                        .orElseThrow();

        // --------------------------------------------

        // --------------------------------------------
        // 12. Verify recovery
        // --------------------------------------------

        assertEquals(
                IncidentStatus.RESOLVED,
                recoveredAvailability.getStatus()
        );

        assertEquals(
                IncidentStatus.RESOLVED,
                recoveredPerformance.getStatus()
        );

        assertNotNull(recoveredAvailability.getResolvedAt());
        assertNotNull(recoveredPerformance.getResolvedAt());

        // --------------------------------------------
        // 13. Verify detection and recovery alerts
        // --------------------------------------------

        List<Alert> allAlerts =
                alertRepository
                        .findByRecipient_IdOrderByCreatedAtDesc(ownerId);

        assertEquals(4, allAlerts.size());

        assertEquals(
                2,
                allAlerts.stream()
                        .filter(alert ->
                                alert.getAlertType()
                                        == AlertType.INCIDENT_DETECTED
                        )
                        .count()
        );

        assertEquals(
                2,
                allAlerts.stream()
                        .filter(alert ->
                                alert.getAlertType()
                                        == AlertType.INCIDENT_RECOVERED
                        )
                        .count()
        );

        // --------------------------------------------
        // 14. Verify all six monitoring records
        // --------------------------------------------

        List<MonitoringResult> allResults =
                monitoringResultRepository
                        .findByEndpoint_IdOrderByCheckedAtDesc(endpointId);

        assertEquals(6, allResults.size());

        assertEquals(
                3,
                allResults.stream()
                        .filter(result ->
                                result.getStatus() == MonitoringStatus.TIMEOUT
                        )
                        .count()
        );

        assertEquals(
                3,
                allResults.stream()
                        .filter(result ->
                                result.getStatus() == MonitoringStatus.SUCCESS
                        )
                        .count()
        );
    }
}
