
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class IncidentDetectionPolicy {

    private static final int AVAILABILITY_FAILURE_THRESHOLD = 3;

    private static final int PERFORMANCE_WINDOW_SIZE = 5;
    private static final int SLOW_RESPONSE_THRESHOLD = 2_000;
    private static final int SLOW_RESPONSE_COUNT_THRESHOLD = 3;

    private static final int SECURITY_SIGNAL_THRESHOLD = 3;

    /**
     * Detects repeated consecutive availability failures.
     */
    public boolean shouldDetectAvailability(
            MonitoringStatistics statistics
    ) {

        if (statistics == null) {
            throw new IllegalArgumentException(
                    "Monitoring statistics are required."
            );
        }

        return statistics.consecutiveFailures()
                >= AVAILABILITY_FAILURE_THRESHOLD;
    }

    /**
     * Detects repeated slow responses in the latest five checks.
     *
     * Results must be ordered newest first.
     */
    public boolean shouldDetectPerformance(
            List<MonitoringResult> recentResults
    ) {

        if (recentResults == null) {
            throw new IllegalArgumentException(
                    "Monitoring results are required."
            );
        }

        int slowResponses = 0;

        int checksToEvaluate = Math.min(
                recentResults.size(),
                PERFORMANCE_WINDOW_SIZE
        );

        for (int i = 0; i < checksToEvaluate; i++) {

            MonitoringResult result = recentResults.get(i);

            if (result == null) {
                continue;
            }

            Long responseTime = result.getResponseTimeMs();

            if (responseTime != null
                    && responseTime > SLOW_RESPONSE_THRESHOLD) {

                slowResponses++;
            }
        }

        return slowResponses >= SLOW_RESPONSE_COUNT_THRESHOLD;
    }

    /**
     * Detects repeated unauthorized or forbidden responses.
     *
     * Statistics already apply the existing 30-minute security window.
     */
    public boolean shouldDetectSecuritySignal(
            MonitoringStatistics statistics
    ) {

        if (statistics == null) {
            throw new IllegalArgumentException(
                    "Monitoring statistics are required."
            );
        }

        int securitySignals =
                statistics.unauthorized401Count()
                        + statistics.forbidden403Count();

        return securitySignals >= SECURITY_SIGNAL_THRESHOLD;
    }
}
