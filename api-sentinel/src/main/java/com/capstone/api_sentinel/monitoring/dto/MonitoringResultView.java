package com.capstone.api_sentinel.monitoring.dto;

import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;

import java.time.LocalDateTime;

public record MonitoringResultView(
        Long endpointId,
        String httpMethod,
        String path,
        MonitoringStatus status,
        Integer httpStatusCode,
        Long responseTimeMs,
        String errorMessage,
        LocalDateTime checkedAt
) {
}