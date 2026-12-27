
package com.capstone.api_sentinel.discovery.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.discovery.network.OpenApiDocumentFetcher;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.security.TargetUrlValidator;
import com.capstone.api_sentinel.discovery.service.ApiInventoryService;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.util.List;

@Service
public class DiscoveryService {

    private static final String OPENAPI_PATH = "/v3/api-docs";

    private final ApplicationService applicationService;
    private final TargetUrlValidator targetUrlValidator;
    private final OpenApiDocumentFetcher documentFetcher;
    private final OpenApiParser openApiParser;
    private final ApiInventoryService apiInventoryService;

    public DiscoveryService(
            ApplicationService applicationService,
            TargetUrlValidator targetUrlValidator,
            OpenApiDocumentFetcher documentFetcher,
            OpenApiParser openApiParser,
            ApiInventoryService apiInventoryService
    ) {
        this.applicationService = applicationService;
        this.targetUrlValidator = targetUrlValidator;
        this.documentFetcher = documentFetcher;
        this.openApiParser = openApiParser;
        this.apiInventoryService = apiInventoryService;
    }

    public List<DiscoveredEndpoint> discover(Long applicationId)
            throws IOException {

        // 1. Retrieve application and verify user access.
        Application application =
                applicationService.getApplicationById(applicationId);

        // 2. Only active applications can be discovered.
        if (application.getStatus() != ApplicationStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active applications can be discovered."
            );
        }

        // 3. Verify that authorization was recorded.
        if (application.getAuthorizationConfirmedAt() == null) {
            throw new IllegalStateException(
                    "Application authorization has not been confirmed."
            );
        }

        // 4. Validate the registered base URL.
        URI baseUri =
                targetUrlValidator.validateUrl(application.getBaseUrl());

        // 5. Build the OpenAPI document URL.
        URI openApiUri = baseUri.resolve(OPENAPI_PATH);

        // 6. Resolve and validate destination IP addresses.
        List<InetAddress> validatedAddresses =
                targetUrlValidator.validateDestination(openApiUri);

        // 7. Fetch the OpenAPI document securely.
        String openApiJson =
                documentFetcher.fetch(openApiUri, validatedAddresses);

        // 8. Parse and return discovered endpoints.
        List<DiscoveredEndpoint> discoveredEndpoints =
                openApiParser.parse(openApiJson);

// Synchronize discovered endpoints with the database inventory.
        apiInventoryService.synchronizeEndpoints(
                application,
                discoveredEndpoints
        );

        return discoveredEndpoints;    }
}
