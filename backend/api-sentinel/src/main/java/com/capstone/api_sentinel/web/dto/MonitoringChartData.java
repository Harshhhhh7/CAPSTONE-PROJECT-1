package com.capstone.api_sentinel.web.dto;

import java.util.List;

public record MonitoringChartData(
        List<String> labels,
        List<Long> successfulChecks,
        List<Long> failedChecks
) {
}