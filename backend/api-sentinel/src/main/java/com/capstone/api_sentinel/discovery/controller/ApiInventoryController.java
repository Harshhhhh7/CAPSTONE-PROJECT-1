
package com.capstone.api_sentinel.discovery.controller;

import com.capstone.api_sentinel.discovery.dto.ApiInventoryResponse;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.service.ApiInventoryService;
import com.capstone.api_sentinel.monitoring.dto.ConfigureEndpointTestParametersRequest;
import com.capstone.api_sentinel.monitoring.dto.ConfigureEndpointTestParametersResponse;
import com.capstone.api_sentinel.monitoring.service.EndpointTestParameterService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ApiInventoryController {

    private final ApiInventoryService apiInventoryService;
    private final EndpointTestParameterService endpointTestParameterService;

    public ApiInventoryController(
            ApiInventoryService apiInventoryService,
            EndpointTestParameterService endpointTestParameterService) {

        this.apiInventoryService = apiInventoryService;
        this.endpointTestParameterService = endpointTestParameterService;
    }

    @GetMapping("/applications/{applicationId}/endpoints")
    public ResponseEntity<ApiInventoryResponse> getApplicationEndpoints(
            @PathVariable Long applicationId) {

        List<ApiEndpoint> endpoints =
                apiInventoryService.getApplicationEndpoints(applicationId);

        ApiInventoryResponse response =
                ApiInventoryResponse.from(applicationId, endpoints);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/endpoints/{endpointId}/test-parameters")
    public ResponseEntity<ConfigureEndpointTestParametersResponse>
    configureEndpointTestParameters(
            @PathVariable Long endpointId,
            @RequestBody ConfigureEndpointTestParametersRequest request) {

        Map<String, String> savedParameters =
                endpointTestParameterService.configureParameters(
                        endpointId,
                        request.getParameters());

        ConfigureEndpointTestParametersResponse response =
                new ConfigureEndpointTestParametersResponse(
                        "Test parameters configured successfully.",
                        savedParameters);

        return ResponseEntity.ok(response);
    }
}
