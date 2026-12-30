
package com.capstone.api_sentinel.discovery.dto;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;

import java.time.LocalDateTime;
import java.util.List;

public record ApiEndpointResponse(

        Long id,
        String path,
        String httpMethod,
        String summary,
        String operationId,

        ApiEndpointStatus status,
        ApiSafetyLevel safetyLevel,

        BusinessPriority businessPriority,
        String priorityExplanation,

        boolean deprecated,
        List<String> tags,

        LocalDateTime firstDiscoveredAt,
        LocalDateTime lastDiscoveredAt

) {

    public static ApiEndpointResponse from(ApiEndpoint endpoint) {

        return new ApiEndpointResponse(
                endpoint.getId(),
                endpoint.getPath(),
                endpoint.getHttpMethod(),
                endpoint.getSummary(),
                endpoint.getOperationId(),

                endpoint.getStatus(),
                endpoint.getSafetyLevel(),

                endpoint.getBusinessPriority(),
                endpoint.getPriorityExplanation(),

                endpoint.isDeprecated(),
                endpoint.getTags(),

                endpoint.getFirstDiscoveredAt(),
                endpoint.getLastDiscoveredAt()
        );
    }
}
