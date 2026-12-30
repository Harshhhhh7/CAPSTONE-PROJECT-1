package com.capstone.api_sentinel.risk.dto;

/**
 * Aggregated monitoring statistics used by the risk engine.
 *
 * The monitoring engine will provide these values later.
 */
public record MonitoringStatistics(
        int totalChecks,
        int failedChecks,
        long averageResponseTimeMs,
        int consecutiveFailures,
        int unauthorized401Count,
        int forbidden403Count
) {
}