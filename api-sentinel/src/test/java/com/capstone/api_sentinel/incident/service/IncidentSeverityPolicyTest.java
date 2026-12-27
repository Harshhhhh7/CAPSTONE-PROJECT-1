
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import com.capstone.api_sentinel.incident.entity.IncidentType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IncidentSeverityPolicyTest {

    private final IncidentSeverityPolicy policy =
            new IncidentSeverityPolicy();

    @Test
    void shouldDetermineAllAvailabilitySeverities() {
        assertEquals(IncidentSeverity.CRITICAL,
                policy.determineSeverity(
                        IncidentType.AVAILABILITY,
                        BusinessPriority.CRITICAL));

        assertEquals(IncidentSeverity.HIGH,
                policy.determineSeverity(
                        IncidentType.AVAILABILITY,
                        BusinessPriority.HIGH));

        assertEquals(IncidentSeverity.MEDIUM,
                policy.determineSeverity(
                        IncidentType.AVAILABILITY,
                        BusinessPriority.MEDIUM));

        assertEquals(IncidentSeverity.LOW,
                policy.determineSeverity(
                        IncidentType.AVAILABILITY,
                        BusinessPriority.LOW));
    }

    @Test
    void shouldDetermineAllPerformanceSeverities() {
        assertEquals(IncidentSeverity.HIGH,
                policy.determineSeverity(
                        IncidentType.PERFORMANCE,
                        BusinessPriority.CRITICAL));

        assertEquals(IncidentSeverity.HIGH,
                policy.determineSeverity(
                        IncidentType.PERFORMANCE,
                        BusinessPriority.HIGH));

        assertEquals(IncidentSeverity.MEDIUM,
                policy.determineSeverity(
                        IncidentType.PERFORMANCE,
                        BusinessPriority.MEDIUM));

        assertEquals(IncidentSeverity.LOW,
                policy.determineSeverity(
                        IncidentType.PERFORMANCE,
                        BusinessPriority.LOW));
    }

    @Test
    void shouldDetermineAllSecuritySignalSeverities() {
        assertEquals(IncidentSeverity.HIGH,
                policy.determineSeverity(
                        IncidentType.SECURITY_SIGNAL,
                        BusinessPriority.CRITICAL));

        assertEquals(IncidentSeverity.HIGH,
                policy.determineSeverity(
                        IncidentType.SECURITY_SIGNAL,
                        BusinessPriority.HIGH));

        assertEquals(IncidentSeverity.MEDIUM,
                policy.determineSeverity(
                        IncidentType.SECURITY_SIGNAL,
                        BusinessPriority.MEDIUM));

        assertEquals(IncidentSeverity.LOW,
                policy.determineSeverity(
                        IncidentType.SECURITY_SIGNAL,
                        BusinessPriority.LOW));
    }

    @Test
    void shouldRejectNullIncidentType() {
        assertThrows(IllegalArgumentException.class,
                () -> policy.determineSeverity(
                        null,
                        BusinessPriority.HIGH));
    }

    @Test
    void shouldRejectNullBusinessPriority() {
        assertThrows(IllegalArgumentException.class,
                () -> policy.determineSeverity(
                        IncidentType.AVAILABILITY,
                        null));
    }
}
