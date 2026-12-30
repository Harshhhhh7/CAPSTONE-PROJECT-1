
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.alert.service.AlertService;
import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentEvidence;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import com.capstone.api_sentinel.incident.repository.IncidentEvidenceRepository;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.monitoring.service.MonitoringStatisticsService;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentDetectionServiceTest {

    @Mock
    private MonitoringResultRepository monitoringResultRepository;

    @Mock
    private MonitoringStatisticsService monitoringStatisticsService;

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private IncidentEvidenceRepository incidentEvidenceRepository;

    @Mock
    private IncidentAnalysisService incidentAnalysisService;

    @Mock
    private AlertService alertService;

    private IncidentDetectionService incidentDetectionService;

    private ApiEndpoint endpoint;

    private MonitoringResult currentResult;

    private static final Long INCIDENT_ID = 900L;

    @BeforeEach
    void setUp() {

        incidentDetectionService = new IncidentDetectionService(
                monitoringResultRepository,
                monitoringStatisticsService,
                incidentRepository,
                incidentEvidenceRepository,
                new IncidentDetectionPolicy(),
                new IncidentSeverityPolicy(),
                incidentAnalysisService,
                new BusinessImpactCalculator(),
                alertService
        );

        endpoint = mock(ApiEndpoint.class);
        currentResult = mock(MonitoringResult.class);
    }

    private void stubCurrentResult() {

        when(endpoint.getId()).thenReturn(10L);

        when(endpoint.getBusinessPriority())
                .thenReturn(BusinessPriority.CRITICAL);

        when(currentResult.getEndpoint()).thenReturn(endpoint);
    }

    private void stubIncidentSaveWithGeneratedId() {

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> {

                    Incident savedIncident = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            savedIncident,
                            "id",
                            INCIDENT_ID
                    );

                    return savedIncident;
                });
    }

    private MonitoringResult slowResult(Long id) {

        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getId()).thenReturn(id);
        when(result.getEndpoint()).thenReturn(endpoint);
        when(result.getResponseTimeMs()).thenReturn(3000L);

        return result;
    }

    private MonitoringResult normalResult() {

        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getResponseTimeMs()).thenReturn(500L);

        return result;
    }

    private MonitoringResult securityResult(Long id, int statusCode) {

        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getId()).thenReturn(id);
        when(result.getEndpoint()).thenReturn(endpoint);
        when(result.getHttpStatusCode()).thenReturn(statusCode);
        when(result.getCheckedAt()).thenReturn(LocalDateTime.now());

        return result;
    }

    private MonitoringResult availabilityFailureResult(Long id) {

        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getId()).thenReturn(id);
        when(result.getEndpoint()).thenReturn(endpoint);
        when(result.getStatus()).thenReturn(MonitoringStatus.TIMEOUT);

        return result;
    }

    // --------------------------------------------------
    // AVAILABILITY INCIDENT CREATION
    // --------------------------------------------------

    @Test
    void shouldCreateAvailabilityIncidentAfterThreeConsecutiveFailures() {

        stubCurrentResult();

        Application application = mock(Application.class);

        when(endpoint.getApplication()).thenReturn(application);

        when(monitoringResultRepository.findById(100L))
                .thenReturn(Optional.of(currentResult));

        when(monitoringStatisticsService.calculateForEndpoint(10L))
                .thenReturn(new MonitoringStatistics(
                        5, 3, 500, 3, 0, 0
                ));

        List<MonitoringResult> failureResults = List.of(
                availabilityFailureResult(101L),
                availabilityFailureResult(102L),
                availabilityFailureResult(103L)
        );

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(10L))
                .thenReturn(failureResults);

        when(incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        eq(10L),
                        eq(IncidentType.AVAILABILITY),
                        anyCollection()
                ))
                .thenReturn(Optional.empty());

        stubIncidentSaveWithGeneratedId();

        incidentDetectionService.analyzeMonitoringResult(100L);

        ArgumentCaptor<Incident> captor =
                ArgumentCaptor.forClass(Incident.class);

        verify(incidentRepository).save(captor.capture());

        Incident savedIncident = captor.getValue();

        assertEquals(
                IncidentType.AVAILABILITY,
                savedIncident.getIncidentType()
        );

        assertEquals(
                IncidentSeverity.CRITICAL,
                savedIncident.getSeverity()
        );

        assertEquals(
                IncidentStatus.OPEN,
                savedIncident.getStatus()
        );

        assertEquals(
                "API availability failure",
                savedIncident.getTitle()
        );

        assertEquals(16, savedIncident.getBusinessImpactScore());

        assertEquals(
                com.capstone.api_sentinel.incident.entity.BusinessImpactLevel.CRITICAL,
                savedIncident.getBusinessImpactLevel()
        );

        assertNotNull(savedIncident.getBusinessImpactExplanation());

        verify(incidentEvidenceRepository, times(3))
                .save(any(IncidentEvidence.class));

        verify(incidentAnalysisService)
                .analyzeIncident(INCIDENT_ID);

        verify(alertService).createAlertForIncident(
                savedIncident,
                "API availability failure",
                "The endpoint has experienced 3 consecutive availability failures. "
                        + "The configured detection threshold is 3."
        );
    }

    // --------------------------------------------------
    // PERFORMANCE INCIDENT CREATION
    // --------------------------------------------------

    @Test
    void shouldCreatePerformanceIncidentAfterRepeatedSlowResponses() {

        stubCurrentResult();

        when(monitoringResultRepository.findById(100L))
                .thenReturn(Optional.of(currentResult));

        when(monitoringStatisticsService.calculateForEndpoint(10L))
                .thenReturn(new MonitoringStatistics(
                        5, 0, 3000, 0, 0, 0
                ));

        List<MonitoringResult> recentResults = List.of(
                slowResult(200L),
                slowResult(201L),
                slowResult(202L),
                normalResult(),
                normalResult()
        );

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(10L))
                .thenReturn(recentResults);

        when(incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        eq(10L),
                        eq(IncidentType.PERFORMANCE),
                        anyCollection()
                ))
                .thenReturn(Optional.empty());

        stubIncidentSaveWithGeneratedId();

        incidentDetectionService.analyzeMonitoringResult(100L);

        ArgumentCaptor<Incident> captor =
                ArgumentCaptor.forClass(Incident.class);

        verify(incidentRepository).save(captor.capture());

        Incident savedIncident = captor.getValue();

        assertEquals(
                IncidentType.PERFORMANCE,
                savedIncident.getIncidentType()
        );

        assertEquals(
                IncidentSeverity.HIGH,
                savedIncident.getSeverity()
        );

        assertEquals(12, savedIncident.getBusinessImpactScore());

        assertEquals(
                com.capstone.api_sentinel.incident.entity.BusinessImpactLevel.CRITICAL,
                savedIncident.getBusinessImpactLevel()
        );

        verify(incidentEvidenceRepository, times(3))
                .save(any(IncidentEvidence.class));

        verify(incidentAnalysisService)
                .analyzeIncident(INCIDENT_ID);

        verify(alertService).createAlertForIncident(
                savedIncident,
                "API response time degradation",
                "At least 3 of the latest 5 monitoring results "
                        + "exceeded the 2000 ms response-time threshold."
        );
    }

    // --------------------------------------------------
    // SECURITY SIGNAL CREATION
    // --------------------------------------------------

    @Test
    void shouldCreateSecuritySignalAfterRepeatedUnauthorizedResponses() {

        stubCurrentResult();

        when(monitoringResultRepository.findById(100L))
                .thenReturn(Optional.of(currentResult));

        when(monitoringStatisticsService.calculateForEndpoint(10L))
                .thenReturn(new MonitoringStatistics(
                        5, 0, 500, 0, 2, 1
                ));

        List<MonitoringResult> recentResults = List.of(
                securityResult(301L, 401),
                securityResult(302L, 403),
                securityResult(303L, 401)
        );

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(10L))
                .thenReturn(recentResults);

        when(incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        eq(10L),
                        eq(IncidentType.SECURITY_SIGNAL),
                        anyCollection()
                ))
                .thenReturn(Optional.empty());

        stubIncidentSaveWithGeneratedId();

        incidentDetectionService.analyzeMonitoringResult(100L);

        ArgumentCaptor<Incident> captor =
                ArgumentCaptor.forClass(Incident.class);

        verify(incidentRepository).save(captor.capture());

        Incident savedIncident = captor.getValue();

        assertEquals(
                IncidentType.SECURITY_SIGNAL,
                savedIncident.getIncidentType()
        );

        assertEquals(
                IncidentSeverity.HIGH,
                savedIncident.getSeverity()
        );

        assertEquals(12, savedIncident.getBusinessImpactScore());

        assertEquals(
                com.capstone.api_sentinel.incident.entity.BusinessImpactLevel.CRITICAL,
                savedIncident.getBusinessImpactLevel()
        );

        verify(incidentEvidenceRepository, times(3))
                .save(any(IncidentEvidence.class));

        verify(incidentAnalysisService)
                .analyzeIncident(INCIDENT_ID);

        verify(alertService).createAlertForIncident(
                savedIncident,
                "Repeated authentication or authorization failures",
                "At least 3 HTTP 401/403 responses were recorded "
                        + "within the recent monitoring window. "
                        + "This is a security signal, not confirmation of an attack."
        );
    }

    // --------------------------------------------------
    // UPDATE EXISTING INCIDENT WITH NEW EVIDENCE
    // --------------------------------------------------

    @Test
    void shouldUpdateExistingActiveIncidentInsteadOfCreatingNewOne() {

        stubCurrentResult();

        when(monitoringResultRepository.findById(100L))
                .thenReturn(Optional.of(currentResult));

        when(monitoringStatisticsService.calculateForEndpoint(10L))
                .thenReturn(new MonitoringStatistics(
                        5, 3, 500, 3, 0, 0
                ));

        MonitoringResult newFailure =
                availabilityFailureResult(501L);

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(10L))
                .thenReturn(List.of(newFailure));

        Incident existingIncident = mock(Incident.class);

        when(existingIncident.getId()).thenReturn(INCIDENT_ID);

        when(existingIncident.getEndpoint()).thenReturn(endpoint);

        when(existingIncident.getSeverity())
                .thenReturn(IncidentSeverity.CRITICAL);

        when(incidentRepository.save(existingIncident))
                .thenReturn(existingIncident);
        when(incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        eq(10L),
                        eq(IncidentType.AVAILABILITY),
                        anyCollection()
                ))
                .thenReturn(Optional.of(existingIncident));

        // The new monitoring result has not previously been recorded
        // as evidence for this incident.
        when(incidentEvidenceRepository
                .existsByIncident_IdAndMonitoringResult_Id(
                        INCIDENT_ID,
                        501L
                ))
                .thenReturn(false);

        incidentDetectionService.analyzeMonitoringResult(100L);

        verify(existingIncident).recordOccurrence(
                eq(IncidentSeverity.CRITICAL),
                anyString(),
                any(LocalDateTime.class)
        );

        verify(existingIncident).updateBusinessImpact(
                eq(16),
                eq(com.capstone.api_sentinel.incident.entity.BusinessImpactLevel.CRITICAL),
                anyString()
        );

        verify(incidentRepository).save(existingIncident);

        verify(incidentRepository, never())
                .save(argThat(incident -> incident != existingIncident));

        verify(incidentEvidenceRepository)
                .save(any(IncidentEvidence.class));

        verify(incidentAnalysisService)
                .analyzeIncident(INCIDENT_ID);

        // Existing incidents must not generate another alert.
        verifyNoInteractions(alertService);
    }

    // --------------------------------------------------
    // VALIDATION TESTS
    // --------------------------------------------------

    @Test
    void shouldRejectInvalidMonitoringResultId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> incidentDetectionService.analyzeMonitoringResult(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> incidentDetectionService.analyzeMonitoringResult(0L)
        );

        verifyNoInteractions(monitoringResultRepository);
        verifyNoInteractions(incidentAnalysisService);
        verifyNoInteractions(alertService);
    }

    @Test
    void shouldThrowExceptionWhenMonitoringResultDoesNotExist() {

        when(monitoringResultRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                jakarta.persistence.EntityNotFoundException.class,
                () -> incidentDetectionService.analyzeMonitoringResult(999L)
        );

        verify(monitoringStatisticsService, never())
                .calculateForEndpoint(anyLong());

        verifyNoInteractions(incidentAnalysisService);
        verifyNoInteractions(alertService);
    }

    // --------------------------------------------------
    // INCIDENT ANALYSIS TESTS
    // --------------------------------------------------

    @Test
    void shouldGenerateAnalysisAfterNewAvailabilityEvidenceIsSaved() {

        stubCurrentResult();

        Application application = mock(Application.class);

        when(endpoint.getApplication()).thenReturn(application);

        when(monitoringResultRepository.findById(100L))
                .thenReturn(Optional.of(currentResult));

        when(monitoringStatisticsService.calculateForEndpoint(10L))
                .thenReturn(new MonitoringStatistics(
                        5, 3, 500, 3, 0, 0
                ));

        MonitoringResult failureResult =
                availabilityFailureResult(401L);

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(10L))
                .thenReturn(List.of(failureResult));

        when(incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        eq(10L),
                        eq(IncidentType.AVAILABILITY),
                        anyCollection()
                ))
                .thenReturn(Optional.empty());

        stubIncidentSaveWithGeneratedId();

        incidentDetectionService.analyzeMonitoringResult(100L);

        verify(incidentEvidenceRepository)
                .save(any(IncidentEvidence.class));

        verify(incidentAnalysisService)
                .analyzeIncident(INCIDENT_ID);

        verify(alertService).createAlertForIncident(
                any(Incident.class),
                eq("API availability failure"),
                anyString()
        );
    }

    @Test
    void shouldNotGenerateAnalysisWhenEvidenceAlreadyExists() {

        stubCurrentResult();

        when(currentResult.getId()).thenReturn(100L);
        when(currentResult.getStatus()).thenReturn(MonitoringStatus.TIMEOUT);

        when(monitoringResultRepository.findById(100L))
                .thenReturn(Optional.of(currentResult));

        when(monitoringStatisticsService.calculateForEndpoint(10L))
                .thenReturn(new MonitoringStatistics(
                        5, 3, 500, 3, 0, 0
                ));

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(10L))
                .thenReturn(List.of(currentResult));

        Incident existingIncident = mock(Incident.class);

        when(existingIncident.getId()).thenReturn(INCIDENT_ID);

        when(incidentRepository
                .findFirstByEndpoint_IdAndIncidentTypeAndStatusInOrderByDetectedAtDesc(
                        eq(10L),
                        eq(IncidentType.AVAILABILITY),
                        anyCollection()
                ))
                .thenReturn(Optional.of(existingIncident));

        // The evidence already exists for this incident.
        when(incidentEvidenceRepository
                .existsByIncident_IdAndMonitoringResult_Id(
                        INCIDENT_ID,
                        100L
                ))
                .thenReturn(true);

        incidentDetectionService.analyzeMonitoringResult(100L);

        verify(incidentEvidenceRepository)
                .existsByIncident_IdAndMonitoringResult_Id(
                        INCIDENT_ID,
                        100L
                );

        verify(incidentEvidenceRepository, never())
                .save(any(IncidentEvidence.class));

        // No genuinely new evidence means no incident update.
        verify(existingIncident, never())
                .recordOccurrence(
                        any(IncidentSeverity.class),
                        anyString(),
                        any(LocalDateTime.class)
                );

        verify(incidentRepository, never())
                .save(any(Incident.class));

        verifyNoInteractions(incidentAnalysisService);
        verifyNoInteractions(alertService);
    }
}
