
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecoveryDetectionPolicyTest {

    private RecoveryDetectionPolicy policy;

    private Incident incident;

    private LocalDateTime lastObservedAt;

    @BeforeEach
    void setUp() {
        policy = new RecoveryDetectionPolicy();

        incident = mock(Incident.class);

        lastObservedAt = LocalDateTime.of(2026, 11, 29, 10, 0);

        when(incident.getLastObservedAt()).thenReturn(lastObservedAt);
    }

    private MonitoringResult successfulCheck(
            LocalDateTime checkedAt,
            long responseTimeMs) {

        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getStatus()).thenReturn(MonitoringStatus.SUCCESS);
        when(result.getCheckedAt()).thenReturn(checkedAt);
        when(result.getResponseTimeMs()).thenReturn(responseTimeMs);

        return result;
    }

    private MonitoringResult failedCheck(LocalDateTime checkedAt) {
        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getStatus()).thenReturn(MonitoringStatus.HTTP_ERROR);
        when(result.getCheckedAt()).thenReturn(checkedAt);

        return result;
    }

    private List<MonitoringResult> threeHealthyChecks() {
        return List.of(
                successfulCheck(lastObservedAt.plusMinutes(3), 500),
                successfulCheck(lastObservedAt.plusMinutes(2), 600),
                successfulCheck(lastObservedAt.plusMinutes(1), 700)
        );
    }

    @Test
    void shouldRecoverAvailabilityAfterThreeSuccessfulChecks() {
        assertTrue(policy.shouldRecoverAvailability(
                incident, threeHealthyChecks()));
    }

    @Test
    void shouldNotRecoverAvailabilityWithFewerThanThreeChecks() {
        List<MonitoringResult> results = List.of(
                successfulCheck(lastObservedAt.plusMinutes(2), 500),
                successfulCheck(lastObservedAt.plusMinutes(1), 600)
        );

        assertFalse(policy.shouldRecoverAvailability(incident, results));
    }

    @Test
    void shouldNotRecoverAvailabilityWhenOneCheckFails() {
        List<MonitoringResult> results = List.of(
                successfulCheck(lastObservedAt.plusMinutes(3), 500),
                failedCheck(lastObservedAt.plusMinutes(2)),
                successfulCheck(lastObservedAt.plusMinutes(1), 700)
        );

        assertFalse(policy.shouldRecoverAvailability(incident, results));
    }

    @Test
    void shouldNotRecoverWhenChecksAreNotNewerThanIncidentObservation() {
        List<MonitoringResult> results = List.of(
                successfulCheck(lastObservedAt, 500),
                successfulCheck(lastObservedAt.minusMinutes(1), 600),
                successfulCheck(lastObservedAt.minusMinutes(2), 700)
        );

        assertFalse(policy.shouldRecoverAvailability(incident, results));
    }

    @Test
    void shouldRecoverPerformanceWhenAllThreeChecksAreFast() {
        assertTrue(policy.shouldRecoverPerformance(
                incident, threeHealthyChecks()));
    }

    @Test
    void shouldNotRecoverPerformanceWhenResponseTimeIsTooHigh() {
        List<MonitoringResult> results = List.of(
                successfulCheck(lastObservedAt.plusMinutes(3), 500),
                successfulCheck(lastObservedAt.plusMinutes(2), 2000),
                successfulCheck(lastObservedAt.plusMinutes(1), 700)
        );

        assertFalse(policy.shouldRecoverPerformance(incident, results));
    }

    @Test
    void shouldNotRecoverPerformanceWhenResponseTimeIsMissing() {
        MonitoringResult result = mock(MonitoringResult.class);

        when(result.getStatus()).thenReturn(MonitoringStatus.SUCCESS);
        when(result.getCheckedAt()).thenReturn(lastObservedAt.plusMinutes(3));
        when(result.getResponseTimeMs()).thenReturn(null);

        List<MonitoringResult> results = List.of(
                result,
                successfulCheck(lastObservedAt.plusMinutes(2), 500),
                successfulCheck(lastObservedAt.plusMinutes(1), 600)
        );

        assertFalse(policy.shouldRecoverPerformance(incident, results));
    }

    @Test
    void shouldRejectNullIncident() {
        assertThrows(
                IllegalArgumentException.class,
                () -> policy.shouldRecoverAvailability(null, threeHealthyChecks())
        );
    }

    @Test
    void shouldRejectNullMonitoringResults() {
        assertThrows(
                IllegalArgumentException.class,
                () -> policy.shouldRecoverAvailability(incident, null)
        );
    }
}
