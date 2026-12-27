
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IncidentDetectionPolicyTest {

    private IncidentDetectionPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new IncidentDetectionPolicy();
    }

    @Test
    void shouldDetectAvailabilityAfterThreeConsecutiveFailures() {

        MonitoringStatistics statistics =
                new MonitoringStatistics(10, 3, 500, 3, 0, 0);

        assertTrue(policy.shouldDetectAvailability(statistics));
    }

    @Test
    void shouldNotDetectAvailabilityBeforeThreeFailures() {

        MonitoringStatistics statistics =
                new MonitoringStatistics(10, 2, 500, 2, 0, 0);

        assertFalse(policy.shouldDetectAvailability(statistics));
    }

    @Test
    void shouldDetectPerformanceWithThreeSlowResponses() {

        MonitoringResult result1 = mock(MonitoringResult.class);
        MonitoringResult result2 = mock(MonitoringResult.class);
        MonitoringResult result3 = mock(MonitoringResult.class);
        MonitoringResult result4 = mock(MonitoringResult.class);
        MonitoringResult result5 = mock(MonitoringResult.class);

        when(result1.getResponseTimeMs()).thenReturn(3000L);
        when(result2.getResponseTimeMs()).thenReturn(2500L);
        when(result3.getResponseTimeMs()).thenReturn(4000L);
        when(result4.getResponseTimeMs()).thenReturn(1000L);
        when(result5.getResponseTimeMs()).thenReturn(500L);

        assertTrue(policy.shouldDetectPerformance(
                List.of(result1, result2, result3, result4, result5)
        ));
    }

    @Test
    void shouldNotDetectPerformanceWithOnlyTwoSlowResponses() {

        MonitoringResult result1 = mock(MonitoringResult.class);
        MonitoringResult result2 = mock(MonitoringResult.class);
        MonitoringResult result3 = mock(MonitoringResult.class);

        when(result1.getResponseTimeMs()).thenReturn(3000L);
        when(result2.getResponseTimeMs()).thenReturn(2500L);
        when(result3.getResponseTimeMs()).thenReturn(1000L);

        assertFalse(policy.shouldDetectPerformance(
                List.of(result1, result2, result3)
        ));
    }

    @Test
    void shouldDetectSecuritySignalAfterThreeCombinedResponses() {

        MonitoringStatistics statistics =
                new MonitoringStatistics(10, 0, 500, 0, 2, 1);

        assertTrue(policy.shouldDetectSecuritySignal(statistics));
    }

    @Test
    void shouldNotDetectSecuritySignalBeforeThreeResponses() {

        MonitoringStatistics statistics =
                new MonitoringStatistics(10, 0, 500, 0, 1, 1);

        assertFalse(policy.shouldDetectSecuritySignal(statistics));
    }

    @Test
    void shouldRejectNullStatistics() {

        assertThrows(
                IllegalArgumentException.class,
                () -> policy.shouldDetectAvailability(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> policy.shouldDetectSecuritySignal(null)
        );
    }

    @Test
    void shouldRejectNullMonitoringResults() {

        assertThrows(
                IllegalArgumentException.class,
                () -> policy.shouldDetectPerformance(null)
        );
    }
}
