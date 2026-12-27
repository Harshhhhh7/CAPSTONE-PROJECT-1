
package com.capstone.api_sentinel.monitoring.dto;

import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;

import java.time.LocalDateTime;

public record EndpointMonitoringView(

        Long endpointId,

        String httpMethod,

        String path,

        ApiSafetyLevel safetyLevel,

        ApiEndpointStatus endpointStatus,

        String monitoringStatus,

        String skipReason,

        Integer httpStatusCode,

        Long responseTimeMs,

        String errorMessage,

        LocalDateTime checkedAt

) {
}
