
package com.capstone.api_sentinel.monitoring.dto;

import java.util.List;

public record ApplicationMonitoringSummary(
        int totalChecks,
        int successfulChecks,
        int failedChecks,
        List<MonitoringResultView> endpointLatestResults,
        List<MonitoringResultView> recentResults,
        List<EndpointMonitoringView> endpointMonitoringOverview
) {
}
