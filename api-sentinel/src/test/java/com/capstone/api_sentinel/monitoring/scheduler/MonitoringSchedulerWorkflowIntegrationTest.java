
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.network.EndpointHealthChecker;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;

import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;

import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class MonitoringSchedulerWorkflowIntegrationTest {

    @Autowired
    private MonitoringScheduler monitoringScheduler;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApiEndpointRepository apiEndpointRepository;

    @Autowired
    private MonitoringResultRepository monitoringResultRepository;

    @Autowired
    private RiskAssessmentRepository riskAssessmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Mock only the external HTTP operation.
    @MockitoBean
    private EndpointHealthChecker healthChecker;

    @Test
    void shouldMonitorDueEndpointThroughCompleteSchedulerWorkflow() {

        // --------------------------------------------
        // 1. Create application owner
        // --------------------------------------------

        User owner = new User(
                "Scheduler Workflow Owner",
                "scheduler.workflow@example.com",
                passwordEncoder.encode("TestPassword@2026")
        );

        owner = userRepository.saveAndFlush(owner);

        // --------------------------------------------
        // 2. Create authorized active application
        // --------------------------------------------

        Application application = new Application(
                "Scheduler Workflow API",
                "https://api.scheduler.example",
                owner
        );

        application.setStatus(ApplicationStatus.ACTIVE);

        application.setAuthorizationConfirmedAt(
                LocalDateTime.now()
        );

        application = applicationRepository.saveAndFlush(application);

        // --------------------------------------------
        // 3. Create eligible API endpoint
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
                BusinessPriority.HIGH,
                "Health endpoint used for scheduler integration testing."
        );

        endpoint = apiEndpointRepository.saveAndFlush(endpoint);

        Long endpointId = endpoint.getId();

        // --------------------------------------------
        // 4. Mock external HTTP health check
        // --------------------------------------------

        when(healthChecker.check(any(URI.class), eq("GET")))
                .thenReturn(
                        new EndpointHealthChecker.HealthCheckOutcome(
                                MonitoringStatus.SUCCESS,
                                200,
                                120L,
                                null
                        )
                );

        // --------------------------------------------
        // 5. Execute the real scheduler
        // --------------------------------------------

        /*
         * The endpoint has no previous monitoring result.
         * Therefore, its first monitoring check should be due.
         *
         * This invokes:
         * DueEndpointSelector
         *     -> MonitoringScheduler
         *     -> MonitoringService
         */

        monitoringScheduler.runMonitoringCycle();

        // --------------------------------------------
        // 6. Verify external health check was executed
        // --------------------------------------------

        verify(healthChecker, times(1)).check(
                eq(URI.create("https://api.scheduler.example/health")),
                eq("GET")
        );

        // --------------------------------------------
        // 7. Verify monitoring result was persisted
        // --------------------------------------------

        List<MonitoringResult> results =
                monitoringResultRepository
                        .findByEndpoint_IdOrderByCheckedAtDesc(endpointId);

        assertEquals(1, results.size());

        MonitoringResult result = results.get(0);

        assertEquals(
                MonitoringStatus.SUCCESS,
                result.getStatus()
        );

        assertEquals(
                200,
                result.getHttpStatusCode()
        );

        assertEquals(
                120L,
                result.getResponseTimeMs()
        );

        assertNotNull(result.getCheckedAt());

        // --------------------------------------------
        // 8. Verify provisional risk assessment
        // --------------------------------------------

        RiskAssessment assessment =
                riskAssessmentRepository
                        .findTopByEndpoint_IdOrderByAssessedAtDesc(endpointId)
                        .orElseThrow(() ->
                                new AssertionError(
                                        "Risk assessment was not created."
                                )
                        );

        /*
         * The risk engine needs at least five checks
         * before producing a complete assessment.
         *
         * After the first check, PROVISIONAL is expected.
         */

        assertEquals(
                RiskAssessmentStatus.PROVISIONAL,
                assessment.getStatus()
        );

        // --------------------------------------------
        // 9. Verify exactly one monitoring result exists
        // --------------------------------------------

        assertEquals(
                1,
                monitoringResultRepository
                        .findByEndpoint_IdOrderByCheckedAtDesc(endpointId)
                        .size()
        );
    }
}
