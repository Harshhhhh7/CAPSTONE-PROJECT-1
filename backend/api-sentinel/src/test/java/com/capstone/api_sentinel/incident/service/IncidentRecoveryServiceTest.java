
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.alert.entity.AlertType;
import com.capstone.api_sentinel.alert.service.AlertService;
import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.incident.entity.IncidentStatus;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import com.capstone.api_sentinel.incident.repository.IncidentRepository;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class IncidentRecoveryServiceTest {

    private IncidentRepository incidentRepository;
    private MonitoringResultRepository monitoringResultRepository;
    private RecoveryDetectionPolicy recoveryDetectionPolicy;
    private AlertService alertService;

    private IncidentRecoveryService incidentRecoveryService;

    private List<MonitoringResult> recentResults;

    @BeforeEach
    void setUp() {
        incidentRepository = mock(IncidentRepository.class);
        monitoringResultRepository = mock(MonitoringResultRepository.class);
        recoveryDetectionPolicy = mock(RecoveryDetectionPolicy.class);
        alertService = mock(AlertService.class);

        incidentRecoveryService = new IncidentRecoveryService(
                incidentRepository,
                monitoringResultRepository,
                recoveryDetectionPolicy,
                alertService
        );

        recentResults = List.of(
                mock(MonitoringResult.class),
                mock(MonitoringResult.class),
                mock(MonitoringResult.class)
        );

        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(recentResults);

        when(incidentRepository
                .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                        eq(1L), anyList()))
                .thenReturn(List.of());
    }

    @Test
    void shouldRejectInvalidEndpointId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> incidentRecoveryService.analyzeRecoveryForEndpoint(0L)
        );

        verifyNoInteractions(incidentRepository, monitoringResultRepository);
    }

    @Test
    void shouldReturnZeroWhenEndpointHasFewerThanThreeResults() {
        when(monitoringResultRepository
                .findTop20ByEndpoint_IdOrderByCheckedAtDesc(1L))
                .thenReturn(List.of(mock(MonitoringResult.class)));

        int recovered = incidentRecoveryService.analyzeRecoveryForEndpoint(1L);

        assertEquals(0, recovered);

        verifyNoInteractions(incidentRepository);
        verifyNoInteractions(alertService);
    }

    @Test
    void shouldResolveAvailabilityIncidentAndCreateRecoveryAlert() {
        Incident incident = mock(Incident.class);

        when(incident.getIncidentType()).thenReturn(IncidentType.AVAILABILITY);

        when(incidentRepository
                .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                        eq(1L), anyList()))
                .thenReturn(List.of(incident));

        when(recoveryDetectionPolicy.shouldRecoverAvailability(
                incident, recentResults)).thenReturn(true);

        int recovered = incidentRecoveryService.analyzeRecoveryForEndpoint(1L);

        assertEquals(1, recovered);

        verify(incident).resolve(any());
        verify(incidentRepository).save(incident);

        verify(alertService).createAlertForIncident(
                incident,
                AlertType.INCIDENT_RECOVERED,
                "API recovered",
                "The endpoint has recorded three consecutive healthy "
                        + "monitoring checks. The incident has been marked "
                        + "as resolved."
        );
    }

    @Test
    void shouldResolvePerformanceIncidentWhenPolicyConfirmsRecovery() {
        Incident incident = mock(Incident.class);

        when(incident.getIncidentType()).thenReturn(IncidentType.PERFORMANCE);

        when(incidentRepository
                .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                        eq(1L), anyList()))
                .thenReturn(List.of(incident));

        when(recoveryDetectionPolicy.shouldRecoverPerformance(
                incident, recentResults)).thenReturn(true);

        int recovered = incidentRecoveryService.analyzeRecoveryForEndpoint(1L);

        assertEquals(1, recovered);

        verify(recoveryDetectionPolicy)
                .shouldRecoverPerformance(incident, recentResults);

        verify(incident).resolve(any());
        verify(alertService).createAlertForIncident(
                eq(incident),
                eq(AlertType.INCIDENT_RECOVERED),
                anyString(),
                anyString()
        );
    }

    @Test
    void shouldNotAutomaticallyResolveSecurityIncident() {
        Incident incident = mock(Incident.class);

        when(incident.getIncidentType()).thenReturn(IncidentType.SECURITY_SIGNAL);

        when(incidentRepository
                .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                        eq(1L), anyList()))
                .thenReturn(List.of(incident));

        int recovered = incidentRecoveryService.analyzeRecoveryForEndpoint(1L);

        assertEquals(0, recovered);

        verifyNoInteractions(recoveryDetectionPolicy);
        verify(incident, never()).resolve(any());
        verifyNoInteractions(alertService);
    }

    @Test
    void shouldNotResolveIncidentWhenRecoveryPolicyRejectsIt() {
        Incident incident = mock(Incident.class);

        when(incident.getIncidentType()).thenReturn(IncidentType.AVAILABILITY);

        when(incidentRepository
                .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                        eq(1L), anyList()))
                .thenReturn(List.of(incident));

        when(recoveryDetectionPolicy.shouldRecoverAvailability(
                incident, recentResults)).thenReturn(false);

        int recovered = incidentRecoveryService.analyzeRecoveryForEndpoint(1L);

        assertEquals(0, recovered);

        verify(incident, never()).resolve(any());
        verify(incidentRepository, never()).save(incident);
        verifyNoInteractions(alertService);
    }

    @Test
    void shouldProcessMultipleActiveIncidents() {
        Incident availabilityIncident = mock(Incident.class);
        Incident performanceIncident = mock(Incident.class);

        when(availabilityIncident.getIncidentType())
                .thenReturn(IncidentType.AVAILABILITY);

        when(performanceIncident.getIncidentType())
                .thenReturn(IncidentType.PERFORMANCE);

        when(incidentRepository
                .findByEndpoint_IdAndStatusInOrderByDetectedAtDesc(
                        eq(1L), anyList()))
                .thenReturn(List.of(
                        availabilityIncident,
                        performanceIncident
                ));

        when(recoveryDetectionPolicy.shouldRecoverAvailability(
                availabilityIncident, recentResults)).thenReturn(true);

        when(recoveryDetectionPolicy.shouldRecoverPerformance(
                performanceIncident, recentResults)).thenReturn(true);

        int recovered = incidentRecoveryService.analyzeRecoveryForEndpoint(1L);

        assertEquals(2, recovered);

        verify(availabilityIncident).resolve(any());
        verify(performanceIncident).resolve(any());

        verify(alertService, times(2)).createAlertForIncident(
                any(Incident.class),
                eq(AlertType.INCIDENT_RECOVERED),
                anyString(),
                anyString()
        );
    }
}
