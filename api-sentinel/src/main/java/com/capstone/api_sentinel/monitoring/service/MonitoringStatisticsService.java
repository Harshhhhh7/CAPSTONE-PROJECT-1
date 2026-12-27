
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.monitoring.entity.MonitoringResult;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;
import com.capstone.api_sentinel.monitoring.repository.MonitoringResultRepository;
import com.capstone.api_sentinel.risk.dto.MonitoringStatistics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MonitoringStatisticsService {

    private static final int MAX_RECENT_CHECKS = 20;
    private static final int SECURITY_WINDOW_MINUTES = 30;

    private final MonitoringResultRepository monitoringResultRepository;

    public MonitoringStatisticsService(
            MonitoringResultRepository monitoringResultRepository) {
        this.monitoringResultRepository = monitoringResultRepository;
    }

    @Transactional(readOnly = true)
    public MonitoringStatistics calculateForEndpoint(Long endpointId) {

        if (endpointId == null || endpointId <= 0) {
            throw new IllegalArgumentException(
                    "Endpoint ID must be a positive number");
        }

        // Repository returns newest monitoring results first.
        List<MonitoringResult> results =
                monitoringResultRepository
                        .findTop20ByEndpoint_IdOrderByCheckedAtDesc(endpointId);

        int totalChecks = results.size();
        int failedChecks = 0;
        int consecutiveFailures = 0;

        long totalResponseTime = 0;
        int responseTimeCount = 0;

        int unauthorized401Count = 0;
        int forbidden403Count = 0;

        LocalDateTime securityCutoff =
                LocalDateTime.now().minusMinutes(SECURITY_WINDOW_MINUTES);

        boolean countingConsecutiveFailures = true;

        for (MonitoringResult result : results) {

            boolean availabilityFailure = isAvailabilityFailure(result);

            if (availabilityFailure) {
                failedChecks++;

                if (countingConsecutiveFailures) {
                    consecutiveFailures++;
                }
            } else {
                // Results are newest first. Once a non-failure is found,
                // older failures are not consecutive with the latest result.
                countingConsecutiveFailures = false;
            }

            if (result.getResponseTimeMs() != null) {
                totalResponseTime += result.getResponseTimeMs();
                responseTimeCount++;
            }

            // Security signals: latest 20 attempts, restricted further
            // to attempts within the last 30 minutes.
            if (result.getCheckedAt() != null
                    && !result.getCheckedAt().isBefore(securityCutoff)) {

                Integer statusCode = result.getHttpStatusCode();

                if (statusCode != null && statusCode == 401) {
                    unauthorized401Count++;
                }

                if (statusCode != null && statusCode == 403) {
                    forbidden403Count++;
                }
            }
        }

        long averageResponseTime = responseTimeCount == 0
                ? 0
                : Math.round((double) totalResponseTime / responseTimeCount);

        return new MonitoringStatistics(
                totalChecks,
                failedChecks,
                averageResponseTime,
                consecutiveFailures,
                unauthorized401Count,
                forbidden403Count
        );
    }

    private boolean isAvailabilityFailure(MonitoringResult result) {

        MonitoringStatus status = result.getStatus();

        if (status == MonitoringStatus.TIMEOUT
                || status == MonitoringStatus.CONNECTION_ERROR) {
            return true;
        }

        // Only HTTP 5xx responses count as availability failures.
        // HTTP 401, 403 and other 4xx responses do not.
        return status == MonitoringStatus.HTTP_ERROR
                && result.getHttpStatusCode() != null
                && result.getHttpStatusCode() >= 500;
    }
}
