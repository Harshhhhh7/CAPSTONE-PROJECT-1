
package com.capstone.api_sentinel.discovery.dto;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;

import java.util.List;

public record ApiInventoryResponse(

        Long applicationId,
        int totalEndpoints,
        List<ApiEndpointResponse> endpoints

) {

    public static ApiInventoryResponse from(
            Long applicationId,
            List<ApiEndpoint> apiEndpoints
    ) {

        List<ApiEndpointResponse> endpointResponses =
                apiEndpoints.stream()
                        .map(ApiEndpointResponse::from)
                        .toList();

        return new ApiInventoryResponse(
                applicationId,
                endpointResponses.size(),
                endpointResponses
        );
    }
}
