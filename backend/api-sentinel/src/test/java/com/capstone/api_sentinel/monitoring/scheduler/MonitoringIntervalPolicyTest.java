
package com.capstone.api_sentinel.monitoring.scheduler;

import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.risk.entity.RiskAssessmentStatus;
import com.capstone.api_sentinel.risk.entity.RiskLevel;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MonitoringIntervalPolicyTest {

    private final MonitoringIntervalPolicy policy =
            new MonitoringIntervalPolicy();

    @Test
    void shouldReturnCorrectIntervalForEachRiskLevel() {

        assertEquals(
                Duration.ofMinutes(15),
                policy.getInterval(RiskAssessmentStatus.ASSESSED, RiskLevel.LOW)
        );

        assertEquals(
                Duration.ofMinutes(5),
                policy.getInterval(RiskAssessmentStatus.ASSESSED, RiskLevel.MEDIUM)
        );

        assertEquals(
                Duration.ofMinutes(2),
                policy.getInterval(RiskAssessmentStatus.ASSESSED, RiskLevel.HIGH)
        );

        assertEquals(
                Duration.ofMinutes(1),
                policy.getInterval(RiskAssessmentStatus.ASSESSED, RiskLevel.CRITICAL)
        );
    }

    @Test
    void shouldUseFiveMinutesForProvisionalAssessment() {

        assertEquals(
                Duration.ofMinutes(5),
                policy.getInterval(RiskAssessmentStatus.PROVISIONAL, null)
        );
    }

    @Test
    void shouldUseFiveMinutesWhenAssessmentIsMissing() {

        assertEquals(
                Duration.ofMinutes(5),
                policy.getInterval(null, null)
        );
    }

    @Test
    void shouldConsiderEndpointDueWhenItHasNoMonitoringHistory() {

        assertTrue(policy.isDue(
                ApiSafetyLevel.SAFE,
                null,
                null,
                null,
                LocalDateTime.now()
        ));
    }

    @Test
    void shouldNeverMonitorRestrictedEndpoint() {

        assertFalse(policy.isDue(
                ApiSafetyLevel.RESTRICTED,
                null,
                null,
                null,
                LocalDateTime.now()
        ));
    }

    @Test
    void shouldNotConsiderEndpointDueBeforeItsIntervalExpires() {

        LocalDateTime lastChecked = LocalDateTime.of(
                2026, 11, 27, 10, 0
        );

        assertFalse(policy.isDue(
                ApiSafetyLevel.SAFE,
                lastChecked,
                RiskAssessmentStatus.ASSESSED,
                RiskLevel.HIGH,
                lastChecked.plusMinutes(1)
        ));
    }

    @Test
    void shouldConsiderEndpointDueWhenItsIntervalExpires() {

        LocalDateTime lastChecked = LocalDateTime.of(
                2026, 11, 27, 10, 0
        );

        assertTrue(policy.isDue(
                ApiSafetyLevel.SAFE,
                lastChecked,
                RiskAssessmentStatus.ASSESSED,
                RiskLevel.HIGH,
                lastChecked.plusMinutes(2)
        ));
    }
}
