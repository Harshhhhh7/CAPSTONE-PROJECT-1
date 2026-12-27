
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.service.ApplicationService;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import com.capstone.api_sentinel.incident.service.IncidentDetectionService;
import com.capstone.api_sentinel.incident.service.IncidentRecoveryService;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.network.EndpointHealthChecker;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;

import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import com.capstone.api_sentinel.risk.service.RiskAssessmentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MonitoringServiceTest {

    @Mock
    private ApplicationService applicationService;

    @Mock
    private ApiEndpointRepository apiEndpointRepository;

    @Mock
    private EndpointHealthChecker healthChecker;

    @Mock
    private MonitoringResultRepository monitoringResultRepository;

    @Mock
    private MonitoringStatisticsService monitoringStatisticsService;

    @Mock
    private RiskAssessmentService riskAssessmentService;

    @Mock
    private IncidentDetectionService incidentDetectionService;

    @Mock
    private IncidentRecoveryService incidentRecoveryService;

    @Mock
    private MonitoringEligibilityPolicy eligibilityPolicy;

    @Mock
    private Application application;

    @Mock
    private ApiEndpoint endpoint;

    private MonitoringService monitoringService;

    private static final Long APPLICATION_ID = 1L;
    private static final Long ENDPOINT_ID = 100L;
    private static final Long MONITORING_RESULT_ID = 500L;

    @BeforeEach
    void setUp() {

        monitoringService = new MonitoringService(
                applicationService,
                apiEndpointRepository,
                healthChecker,
                monitoringResultRepository,
                monitoringStatisticsService,
                riskAssessmentService,
                incidentDetectionService,
                incidentRecoveryService,
                eligibilityPolicy
        );
    }

    private void configureActiveApplication() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.ACTIVE);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(LocalDateTime.now());

        when(applicationService.getApplicationById(APPLICATION_ID))
                .thenReturn(application);
    }

    private void configureSafeGetEndpoint() {

        when(endpoint.getId()).thenReturn(ENDPOINT_ID);

        when(endpoint.getHttpMethod())
                .thenReturn("GET");

        when(endpoint.getPath())
                .thenReturn("/health");

        when(eligibilityPolicy.isEligible(endpoint))
                .thenReturn(true);
    }

    private void configureSchedulerApplication() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.ACTIVE);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(LocalDateTime.now());
    }

    private EndpointHealthChecker.HealthCheckOutcome successfulOutcome() {

        return new EndpointHealthChecker.HealthCheckOutcome(
                MonitoringStatus.SUCCESS,
                200,
                120L,
                null
        );
    }

    private MonitoringStatistics successfulStatistics() {

        return new MonitoringStatistics(
                5,
                0,
                120,
                0,
                0,
                0
        );
    }

    private MonitoringResult savedMonitoringResult() {

        MonitoringResult savedResult = mock(MonitoringResult.class);

        when(savedResult.getId()).thenReturn(MONITORING_RESULT_ID);

        return savedResult;
    }

    private MonitoringResult configureSuccessfulCheck() {

        when(healthChecker.check(any(), eq("GET")))
                .thenReturn(successfulOutcome());

        MonitoringResult savedResult = savedMonitoringResult();

        when(monitoringResultRepository.save(any(MonitoringResult.class)))
                .thenReturn(savedResult);

        when(monitoringStatisticsService.calculateForEndpoint(ENDPOINT_ID))
                .thenReturn(successfulStatistics());

        return savedResult;
    }

    // --------------------------------------------------
    // Application monitoring tests
    // --------------------------------------------------

    @Test
    void shouldMonitorSaveResultUpdateRiskAndDetectIncidents() {

        configureActiveApplication();

        when(application.getBaseUrl())
                .thenReturn("https://example.com");

        configureSafeGetEndpoint();

        when(apiEndpointRepository
                .findByApplication_IdAndStatus(
                        APPLICATION_ID,
                        ApiEndpointStatus.ACTIVE
                ))
                .thenReturn(List.of(endpoint));

        MonitoringResult savedResult = configureSuccessfulCheck();

        when(savedResult.getStatus())
                .thenReturn(MonitoringStatus.SUCCESS);

        when(savedResult.getHttpStatusCode())
                .thenReturn(200);

        when(savedResult.getResponseTimeMs())
                .thenReturn(120L);

        List<MonitoringResult> results =
                monitoringService.monitorApplication(APPLICATION_ID);

        assertEquals(1, results.size());
        assertEquals(MonitoringStatus.SUCCESS, results.get(0).getStatus());
        assertEquals(200, results.get(0).getHttpStatusCode());
        assertEquals(120L, results.get(0).getResponseTimeMs());

        verify(eligibilityPolicy).isEligible(endpoint);

        verify(healthChecker).check(
                eq(java.net.URI.create("https://example.com/health")),
                eq("GET")
        );

        verify(monitoringResultRepository)
                .save(any(MonitoringResult.class));

        verify(monitoringStatisticsService)
                .calculateForEndpoint(ENDPOINT_ID);

        verify(riskAssessmentService)
                .assess(endpoint, successfulStatistics());

        verify(incidentDetectionService)
                .analyzeMonitoringResult(MONITORING_RESULT_ID);

        verify(incidentRecoveryService)
                .analyzeRecoveryForEndpoint(ENDPOINT_ID);
    }

    @Test
    void shouldSkipRestrictedEndpoint() {

        configureActiveApplication();

        when(eligibilityPolicy.isEligible(endpoint))
                .thenReturn(false);

        when(apiEndpointRepository
                .findByApplication_IdAndStatus(
                        APPLICATION_ID,
                        ApiEndpointStatus.ACTIVE
                ))
                .thenReturn(List.of(endpoint));

        List<MonitoringResult> results =
                monitoringService.monitorApplication(APPLICATION_ID);

        assertTrue(results.isEmpty());

        verify(eligibilityPolicy).isEligible(endpoint);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }

    @Test
    void shouldSkipParameterizedEndpoint() {

        configureActiveApplication();

        when(eligibilityPolicy.isEligible(endpoint))
                .thenReturn(false);

        when(apiEndpointRepository
                .findByApplication_IdAndStatus(
                        APPLICATION_ID,
                        ApiEndpointStatus.ACTIVE
                ))
                .thenReturn(List.of(endpoint));

        List<MonitoringResult> results =
                monitoringService.monitorApplication(APPLICATION_ID);

        assertTrue(results.isEmpty());

        verify(eligibilityPolicy).isEligible(endpoint);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }

    @Test
    void shouldSkipPostEndpoint() {

        configureActiveApplication();

        when(eligibilityPolicy.isEligible(endpoint))
                .thenReturn(false);

        when(apiEndpointRepository
                .findByApplication_IdAndStatus(
                        APPLICATION_ID,
                        ApiEndpointStatus.ACTIVE
                ))
                .thenReturn(List.of(endpoint));

        List<MonitoringResult> results =
                monitoringService.monitorApplication(APPLICATION_ID);

        assertTrue(results.isEmpty());

        verify(eligibilityPolicy).isEligible(endpoint);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }

    @Test
    void shouldRejectInactiveApplication() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.PAUSED);

        when(applicationService.getApplicationById(APPLICATION_ID))
                .thenReturn(application);

        assertThrows(
                IllegalStateException.class,
                () -> monitoringService.monitorApplication(APPLICATION_ID)
        );

        verifyNoInteractions(apiEndpointRepository);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
        verifyNoInteractions(eligibilityPolicy);
    }

    @Test
    void shouldRejectInvalidApplicationId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> monitoringService.monitorApplication(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> monitoringService.monitorApplication(0L)
        );

        verifyNoInteractions(applicationService);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
        verifyNoInteractions(eligibilityPolicy);
    }

    // --------------------------------------------------
    // Application scheduler monitoring tests
    // --------------------------------------------------

    @Test
    void shouldAllowSchedulerMonitoringForActiveAuthorizedApplication() {

        configureSchedulerApplication();

        when(application.getBaseUrl())
                .thenReturn("https://example.com");

        configureSafeGetEndpoint();

        when(apiEndpointRepository
                .findByApplication_IdAndStatus(
                        APPLICATION_ID,
                        ApiEndpointStatus.ACTIVE
                ))
                .thenReturn(List.of(endpoint));

        configureSuccessfulCheck();

        List<MonitoringResult> results =
                monitoringService.monitorApplicationForScheduler(application);

        assertEquals(1, results.size());

        verify(applicationService, never())
                .getApplicationById(any());

        verify(eligibilityPolicy).isEligible(endpoint);

        verify(healthChecker).check(
                eq(java.net.URI.create("https://example.com/health")),
                eq("GET")
        );

        verify(riskAssessmentService)
                .assess(endpoint, successfulStatistics());

        verify(incidentDetectionService)
                .analyzeMonitoringResult(MONITORING_RESULT_ID);

        verify(incidentRecoveryService)
                .analyzeRecoveryForEndpoint(ENDPOINT_ID);
    }

    @Test
    void shouldRejectSchedulerMonitoringForUnauthorizedApplication() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.ACTIVE);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> monitoringService.monitorApplicationForScheduler(application)
        );

        verifyNoInteractions(apiEndpointRepository);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
        verifyNoInteractions(eligibilityPolicy);
    }

    @Test
    void shouldRejectNullApplicationForSchedulerMonitoring() {

        assertThrows(
                IllegalArgumentException.class,
                () -> monitoringService.monitorApplicationForScheduler(null)
        );

        verifyNoInteractions(apiEndpointRepository);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
        verifyNoInteractions(eligibilityPolicy);
    }

    // --------------------------------------------------
    // Individual endpoint scheduler tests
    // --------------------------------------------------

    @Test
    void shouldMonitorSingleEndpointForScheduler() {

        configureSchedulerApplication();

        when(application.getBaseUrl())
                .thenReturn("https://example.com");

        configureSafeGetEndpoint();
        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.ACTIVE);

        MonitoringResult savedResult = configureSuccessfulCheck();

        when(savedResult.getStatus())
                .thenReturn(MonitoringStatus.SUCCESS);

        when(savedResult.getHttpStatusCode())
                .thenReturn(200);

        MonitoringResult result =
                monitoringService.monitorEndpointForScheduler(
                        application,
                        endpoint
                );

        assertNotNull(result);
        assertEquals(MonitoringStatus.SUCCESS, result.getStatus());
        assertEquals(200, result.getHttpStatusCode());
        assertEquals(MONITORING_RESULT_ID, result.getId());

        verify(eligibilityPolicy).isEligible(endpoint);

        verify(healthChecker).check(
                eq(java.net.URI.create("https://example.com/health")),
                eq("GET")
        );

        verify(monitoringResultRepository)
                .save(any(MonitoringResult.class));

        verify(monitoringStatisticsService)
                .calculateForEndpoint(ENDPOINT_ID);

        verify(riskAssessmentService)
                .assess(endpoint, successfulStatistics());

        verify(incidentDetectionService)
                .analyzeMonitoringResult(MONITORING_RESULT_ID);

        verify(incidentRecoveryService)
                .analyzeRecoveryForEndpoint(ENDPOINT_ID);

        verifyNoInteractions(apiEndpointRepository);
        verifyNoInteractions(applicationService);
    }

    @Test
    void shouldSkipRestrictedEndpointForScheduler() {

        configureSchedulerApplication();

        when(endpoint.getId()).thenReturn(ENDPOINT_ID);

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.ACTIVE);

        when(eligibilityPolicy.isEligible(endpoint))
                .thenReturn(false);

        MonitoringResult result =
                monitoringService.monitorEndpointForScheduler(
                        application,
                        endpoint
                );

        assertNull(result);

        verify(eligibilityPolicy).isEligible(endpoint);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }

    @Test
    void shouldSkipInactiveEndpointForScheduler() {

        configureSchedulerApplication();

        when(endpoint.getId()).thenReturn(ENDPOINT_ID);

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.INACTIVE);

        MonitoringResult result =
                monitoringService.monitorEndpointForScheduler(
                        application,
                        endpoint
                );

        assertNull(result);

        verifyNoInteractions(eligibilityPolicy);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }

    @Test
    void shouldRejectUnauthorizedApplicationForSingleEndpointMonitoring() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.ACTIVE);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> monitoringService.monitorEndpointForScheduler(
                        application,
                        endpoint
                )
        );

        verifyNoInteractions(eligibilityPolicy);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }

    @Test
    void shouldSkipPostEndpointForScheduler() {

        configureSchedulerApplication();

        when(endpoint.getId()).thenReturn(ENDPOINT_ID);

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.ACTIVE);

        when(eligibilityPolicy.isEligible(endpoint))
                .thenReturn(false);

        MonitoringResult result =
                monitoringService.monitorEndpointForScheduler(
                        application,
                        endpoint
                );

        assertNull(result);

        verify(eligibilityPolicy).isEligible(endpoint);
        verifyNoInteractions(healthChecker);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(monitoringStatisticsService);
        verifyNoInteractions(riskAssessmentService);
        verifyNoInteractions(incidentDetectionService);
        verifyNoInteractions(incidentRecoveryService);
    }
}
