
package com.capstone.api_sentinel.discovery.controller;

import com.capstone.api_sentinel.discovery.dto.DiscoveryResponse;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.service.DiscoveryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/discovery")
public class DiscoveryController {

    private final DiscoveryService discoveryService;

    public DiscoveryController(DiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    @PostMapping
    public ResponseEntity<DiscoveryResponse> discoverApis(
            @PathVariable Long applicationId
    ) throws IOException {

        List<DiscoveredEndpoint> discoveredEndpoints =
                discoveryService.discover(applicationId);

        DiscoveryResponse response =
                DiscoveryResponse.from(applicationId, discoveredEndpoints);

        return ResponseEntity.ok(response);
    }
}
