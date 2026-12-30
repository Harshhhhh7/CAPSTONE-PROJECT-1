
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.monitoring.service.MonitoringEligibilityPolicy;

import com.capstone.api_sentinel.risk.entity.RiskAssessment;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;
import com.capstone.api_sentinel.risk.repository.RiskAssessmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DueEndpointSelectorTest {

    private ApplicationRepository applicationRepository;
    private ApiEndpointRepository apiEndpointRepository;
    private MonitoringResultRepository monitoringResultRepository;
    private RiskAssessmentRepository riskAssessmentRepository;
    private MonitoringIntervalPolicy intervalPolicy;
    private MonitoringEligibilityPolicy eligibilityPolicy;

    private DueEndpointSelector selector;

    private Application application;
    private ApiEndpoint endpoint;

    private static final Long APPLICATION_ID = 10L;
    private static final Long ENDPOINT_ID = 100L;

    @BeforeEach
    void setUp() {

        applicationRepository = mock(ApplicationRepository.class);
        apiEndpointRepository = mock(ApiEndpointRepository.class);
        monitoringResultRepository = mock(MonitoringResultRepository.class);
        riskAssessmentRepository = mock(RiskAssessmentRepository.class);

        intervalPolicy = new MonitoringIntervalPolicy();
        eligibilityPolicy = new MonitoringEligibilityPolicy();

        selector = new DueEndpointSelector(
                applicationRepository,
                apiEndpointRepository,
                monitoringResultRepository,
                riskAssessmentRepository,
                intervalPolicy,
                eligibilityPolicy
        );

        application = mock(Application.class);
        endpoint = mock(ApiEndpoint.class);
    }

    private void configureActiveApplication() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.ACTIVE);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(LocalDateTime.now());

        when(applicationRepository.findAllByStatus(
                ApplicationStatus.ACTIVE
        )).thenReturn(List.of(application));
    }

    private void configureSafeEndpoint() {

        when(endpoint.getId()).thenReturn(ENDPOINT_ID);

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.ACTIVE);

        when(endpoint.getSafetyLevel())
                .thenReturn(ApiSafetyLevel.SAFE);

        when(endpoint.getHttpMethod())
                .thenReturn("GET");

        when(endpoint.getPath())
                .thenReturn("/health");

        when(apiEndpointRepository.findByApplication_IdAndStatus(
                APPLICATION_ID,
                ApiEndpointStatus.ACTIVE
        )).thenReturn(List.of(endpoint));
    }

    @Test
    void shouldSelectEndpointWhenNoMonitoringHistoryExists() {

        LocalDateTime now = LocalDateTime.of(
                2026, 11, 27, 10, 0
        );

        configureActiveApplication();
        configureSafeEndpoint();

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(ENDPOINT_ID))
                .thenReturn(List.of());

        when(riskAssessmentRepository
                .findTopByEndpoint_IdOrderByAssessedAtDesc(ENDPOINT_ID))
                .thenReturn(Optional.empty());

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(now);

        assertEquals(1, result.size());
        assertSame(application, result.get(0).application());
        assertSame(endpoint, result.get(0).endpoint());
    }

    @Test
    void shouldNotSelectHighRiskEndpointBeforeIntervalExpires() {

        LocalDateTime now = LocalDateTime.of(
                2026, 11, 27, 10, 0
        );

        configureActiveApplication();
        configureSafeEndpoint();

        MonitoringResult latestResult = mock(MonitoringResult.class);

        when(latestResult.getCheckedAt())
                .thenReturn(now.minusMinutes(1));

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(ENDPOINT_ID))
                .thenReturn(List.of(latestResult));

        RiskAssessment assessment = mock(RiskAssessment.class);

        when(assessment.getStatus())
                .thenReturn(RiskAssessmentStatus.ASSESSED);

        when(assessment.getRiskLevel())
                .thenReturn(RiskLevel.HIGH);

        when(riskAssessmentRepository
                .findTopByEndpoint_IdOrderByAssessedAtDesc(ENDPOINT_ID))
                .thenReturn(Optional.of(assessment));

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(now);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldSelectHighRiskEndpointWhenTwoMinutesHavePassed() {

        LocalDateTime now = LocalDateTime.of(
                2026, 11, 27, 10, 0
        );

        configureActiveApplication();
        configureSafeEndpoint();

        MonitoringResult latestResult = mock(MonitoringResult.class);

        when(latestResult.getCheckedAt())
                .thenReturn(now.minusMinutes(2));

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(ENDPOINT_ID))
                .thenReturn(List.of(latestResult));

        RiskAssessment assessment = mock(RiskAssessment.class);

        when(assessment.getStatus())
                .thenReturn(RiskAssessmentStatus.ASSESSED);

        when(assessment.getRiskLevel())
                .thenReturn(RiskLevel.HIGH);

        when(riskAssessmentRepository
                .findTopByEndpoint_IdOrderByAssessedAtDesc(ENDPOINT_ID))
                .thenReturn(Optional.of(assessment));

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(now);

        assertEquals(1, result.size());
        assertSame(application, result.get(0).application());
        assertSame(endpoint, result.get(0).endpoint());
    }

    @Test
    void shouldSkipRestrictedEndpoint() {

        configureActiveApplication();

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.ACTIVE);

        when(endpoint.getSafetyLevel())
                .thenReturn(ApiSafetyLevel.RESTRICTED);

        when(endpoint.getHttpMethod())
                .thenReturn("GET");

        when(endpoint.getPath())
                .thenReturn("/health");

        when(apiEndpointRepository.findByApplication_IdAndStatus(
                APPLICATION_ID,
                ApiEndpointStatus.ACTIVE
        )).thenReturn(List.of(endpoint));

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldSkipPostEndpoint() {

        configureActiveApplication();

        configureSafeEndpoint();

        when(endpoint.getHttpMethod()).thenReturn("POST");

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldSkipParameterizedEndpoint() {

        configureActiveApplication();

        configureSafeEndpoint();

        when(endpoint.getPath())
                .thenReturn("/api/products/{id}");

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldSkipInactiveEndpoint() {

        configureActiveApplication();

        configureSafeEndpoint();

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.INACTIVE);

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldSkipEndpointWithoutSafetyClassification() {

        configureActiveApplication();

        configureSafeEndpoint();

        when(endpoint.getSafetyLevel()).thenReturn(null);

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldSkipApplicationWithoutAuthorizationConfirmation() {

        when(application.getId()).thenReturn(APPLICATION_ID);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(null);

        when(applicationRepository.findAllByStatus(
                ApplicationStatus.ACTIVE
        )).thenReturn(List.of(application));

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(apiEndpointRepository);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldReturnEmptyWhenNoActiveApplicationsExist() {

        when(applicationRepository.findAllByStatus(
                ApplicationStatus.ACTIVE
        )).thenReturn(List.of());

        List<DueEndpointCandidate> result =
                selector.findDueEndpoints(LocalDateTime.now());

        assertTrue(result.isEmpty());

        verifyNoInteractions(apiEndpointRepository);
        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(riskAssessmentRepository);
    }

    @Test
    void shouldRejectNullCurrentTime() {

        assertThrows(
                IllegalArgumentException.class,
                () -> selector.findDueEndpoints(null)
        );

        verifyNoInteractions(applicationRepository);
    }
}
