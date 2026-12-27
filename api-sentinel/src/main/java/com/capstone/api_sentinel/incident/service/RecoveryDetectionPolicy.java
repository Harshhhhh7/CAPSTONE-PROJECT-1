package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.incident.entity.Incident;
import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class RecoveryDetectionPolicy {

    private static final int REQUIRED_SUCCESSFUL_CHECKS = 3;
    private static final long PERFORMANCE_THRESHOLD_MS = 2000;

    public boolean shouldRecoverAvailability(
            Incident incident,
            List<MonitoringResult> recentResults) {

        validateInputs(incident, recentResults);

        if (recentResults.size() < REQUIRED_SUCCESSFUL_CHECKS) {
            return false;
        }

        return hasThreeHealthyChecks(incident, recentResults, false);
    }

    public boolean shouldRecoverPerformance(
            Incident incident,
            List<MonitoringResult> recentResults) {

        validateInputs(incident, recentResults);

        if (recentResults.size() < REQUIRED_SUCCESSFUL_CHECKS) {
            return false;
        }

        return hasThreeHealthyChecks(incident, recentResults, true);
    }

    private boolean hasThreeHealthyChecks(
            Incident incident,
            List<MonitoringResult> recentResults,
            boolean checkResponseTime) {

        LocalDateTime lastObservedAt = incident.getLastObservedAt();

        if (lastObservedAt == null) {
            return false;
        }

        for (int i = 0; i < REQUIRED_SUCCESSFUL_CHECKS; i++) {

            MonitoringResult result = recentResults.get(i);

            if (result == null
                    || result.getStatus() != MonitoringStatus.SUCCESS
                    || result.getCheckedAt() == null
                    || !result.getCheckedAt().isAfter(lastObservedAt)) {
                return false;
            }

            if (checkResponseTime) {
                Long responseTime = result.getResponseTimeMs();

                if (responseTime == null
                        || responseTime >= PERFORMANCE_THRESHOLD_MS) {
                    return false;
                }
            }
        }

        return true;
    }

    private void validateInputs(
            Incident incident,
            List<MonitoringResult> recentResults) {

        if (incident == null) {
            throw new IllegalArgumentException("Incident must not be null");
        }

        if (recentResults == null) {
            throw new IllegalArgumentException(
                    "Monitoring results must not be null");
        }
    }
}