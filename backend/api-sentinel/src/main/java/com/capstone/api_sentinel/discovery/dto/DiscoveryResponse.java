
package com.capstone.api_sentinel.discovery.dto;

import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;

import java.util.List;

public record DiscoveryResponse(
        Long applicationId,
        int totalEndpoints,
        List<EndpointResponse> endpoints
) {

    public DiscoveryResponse {
        endpoints = List.copyOf(endpoints);
    }

    public static DiscoveryResponse from(
            Long applicationId,
            List<DiscoveredEndpoint> discoveredEndpoints
    ) {

        List<EndpointResponse> endpointResponses =
                discoveredEndpoints.stream()
                        .map(endpoint -> new EndpointResponse(
                                endpoint.path(),
                                endpoint.httpMethod(),
                                endpoint.summary(),
                                endpoint.operationId()
                        ))
                        .toList();

        return new DiscoveryResponse(
                applicationId,
                endpointResponses.size(),
                endpointResponses
        );
    }

    public record EndpointResponse(
            String path,
            String httpMethod,
            String summary,
            String operationId
    ) {
    }
}
