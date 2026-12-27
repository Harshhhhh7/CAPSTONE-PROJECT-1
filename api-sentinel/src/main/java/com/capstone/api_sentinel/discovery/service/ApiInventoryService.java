
package com.capstone.api_sentinel.discovery.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.discovery.classification.ApiSafetyClassificationService;
import com.capstone.api_sentinel.discovery.classification.BusinessPriorityClassificationService;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApiInventoryService {

    private final ApiEndpointRepository apiEndpointRepository;
    private final ApplicationService applicationService;
    private final ApiSafetyClassificationService safetyClassificationService;
    private final BusinessPriorityClassificationService priorityClassificationService;

    public ApiInventoryService(
            ApiEndpointRepository apiEndpointRepository,
            ApplicationService applicationService,
            ApiSafetyClassificationService safetyClassificationService,
            BusinessPriorityClassificationService priorityClassificationService
    ) {
        this.apiEndpointRepository = apiEndpointRepository;
        this.applicationService = applicationService;
        this.safetyClassificationService = safetyClassificationService;
        this.priorityClassificationService = priorityClassificationService;
    }

    @Transactional
    public void synchronizeEndpoints(
            Application application,
            List<DiscoveredEndpoint> discoveredEndpoints
    ) {
        Long applicationId = application.getId();

        // 1. Retrieve existing endpoints for this application.
        List<ApiEndpoint> existingEndpoints =
                apiEndpointRepository.findByApplication_Id(applicationId);

        // 2. Create a lookup map using HTTP method and path.
        Map<EndpointKey, ApiEndpoint> existingEndpointMap =
                new HashMap<>();

        for (ApiEndpoint endpoint : existingEndpoints) {

            EndpointKey key = new EndpointKey(
                    endpoint.getHttpMethod(),
                    endpoint.getPath()
            );

            existingEndpointMap.put(key, endpoint);

            // 3. Mark existing endpoints inactive.
            endpoint.markInactive();
        }

        LocalDateTime discoveredAt = LocalDateTime.now();

        // 4. Process newly discovered endpoints.
        List<ApiEndpoint> endpointsToSave =
                new ArrayList<>(existingEndpoints);

        for (DiscoveredEndpoint discovered : discoveredEndpoints) {

            EndpointKey key = new EndpointKey(
                    discovered.httpMethod(),
                    discovered.path()
            );

            // 5. Calculate API safety.
            ApiSafetyLevel safetyLevel =
                    safetyClassificationService.classify(discovered);

            // 6. Calculate business priority and explanation.
            BusinessPriorityClassificationService.PriorityClassification priorityResult =
                    priorityClassificationService.classify(discovered);

            ApiEndpoint existingEndpoint =
                    existingEndpointMap.get(key);

            if (existingEndpoint != null) {

                // 7. Reactivate and update an existing endpoint.
                existingEndpoint.refreshFromDiscovery(
                        discovered.summary(),
                        discovered.operationId(),
                        discoveredAt,
                        discovered.deprecated(),
                        discovered.tags()
                );

                // Update safety classification.
                existingEndpoint.updateSafetyLevel(safetyLevel);

                // Update business priority and explanation.
                existingEndpoint.updateBusinessPriority(
                        priorityResult.priority(),
                        priorityResult.explanation()
                );

            } else {

                // 8. Create a new endpoint with OpenAPI metadata.
                ApiEndpoint newEndpoint = new ApiEndpoint(
                        application,
                        discovered.path(),
                        discovered.httpMethod(),
                        discovered.summary(),
                        discovered.operationId(),
                        discovered.deprecated(),
                        discovered.tags()
                );

                // Assign calculated safety classification.
                newEndpoint.updateSafetyLevel(safetyLevel);

                // Assign calculated business priority.
                newEndpoint.updateBusinessPriority(
                        priorityResult.priority(),
                        priorityResult.explanation()
                );

                endpointsToSave.add(newEndpoint);

                // Prevent duplicate creation within this discovery batch.
                existingEndpointMap.put(key, newEndpoint);
            }
        }

        // 9. Save all updated and newly created endpoints.
        apiEndpointRepository.saveAll(endpointsToSave);
    }

    @Transactional(readOnly = true)
    public List<ApiEndpoint> getApplicationEndpoints(Long applicationId) {

        // Verify that the application exists and the user has access.
        applicationService.getApplicationById(applicationId);

        // Retrieve both ACTIVE and INACTIVE endpoints.
        return apiEndpointRepository.findByApplication_Id(applicationId);
    }

    private record EndpointKey(
            String httpMethod,
            String path
    ) {
    }
}
