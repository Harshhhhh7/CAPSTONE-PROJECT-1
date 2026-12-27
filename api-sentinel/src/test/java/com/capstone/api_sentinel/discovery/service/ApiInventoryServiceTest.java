
package com.capstone.api_sentinel.discovery.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.discovery.classification.ApiSafetyClassificationService;
import com.capstone.api_sentinel.discovery.classification.BusinessPriorityClassificationService;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiInventoryServiceTest {

    private ApiEndpointRepository apiEndpointRepository;
    private ApplicationService applicationService;
    private ApiSafetyClassificationService safetyClassificationService;
    private BusinessPriorityClassificationService priorityClassificationService;

    private ApiInventoryService apiInventoryService;
    private Application application;

    @BeforeEach
    void setUp() {

        apiEndpointRepository = mock(ApiEndpointRepository.class);
        applicationService = mock(ApplicationService.class);
        safetyClassificationService = mock(ApiSafetyClassificationService.class);
        priorityClassificationService =
                mock(BusinessPriorityClassificationService.class);

        apiInventoryService = new ApiInventoryService(
                apiEndpointRepository,
                applicationService,
                safetyClassificationService,
                priorityClassificationService
        );

        application = mock(Application.class);

        when(application.getId()).thenReturn(1L);

        when(apiEndpointRepository.findByApplication_Id(1L))
                .thenReturn(List.of());
    }

    @Test
    void shouldSaveNewlyDiscoveredEndpoint() {

        DiscoveredEndpoint discovered = new DiscoveredEndpoint(
                "/api/products",
                "GET",
                "Get all products",
                "getProducts"
        );

        when(safetyClassificationService.classify(discovered))
                .thenReturn(ApiSafetyLevel.SAFE);

        when(priorityClassificationService.classify(discovered))
                .thenReturn(new BusinessPriorityClassificationService.PriorityClassification(
                        BusinessPriority.HIGH,
                        "Core business operation detected."
                ));

        apiInventoryService.synchronizeEndpoints(
                application,
                List.of(discovered)
        );

        verify(safetyClassificationService).classify(discovered);
        verify(priorityClassificationService).classify(discovered);

        verify(apiEndpointRepository).saveAll(
                argThat(endpoints -> {
                    for (ApiEndpoint endpoint : endpoints) {
                        if (endpoint.getPath().equals("/api/products")
                                && endpoint.getHttpMethod().equals("GET")
                                && endpoint.getStatus() == ApiEndpointStatus.ACTIVE
                                && endpoint.getSafetyLevel() == ApiSafetyLevel.SAFE
                                && endpoint.getBusinessPriority() == BusinessPriority.HIGH
                                && endpoint.getPriorityExplanation().equals(
                                "Core business operation detected.")) {
                            return true;
                        }
                    }

                    return false;
                })
        );
    }

    @Test
    void shouldUpdateExistingEndpointInsteadOfCreatingDuplicate() {

        ApiEndpoint existingEndpoint = new ApiEndpoint(
                application,
                "/api/products",
                "GET",
                "Old summary",
                "oldOperation"
        );

        when(apiEndpointRepository.findByApplication_Id(1L))
                .thenReturn(List.of(existingEndpoint));

        DiscoveredEndpoint discovered = new DiscoveredEndpoint(
                "/api/products",
                "GET",
                "Updated product summary",
                "getProducts"
        );

        when(safetyClassificationService.classify(discovered))
                .thenReturn(ApiSafetyLevel.CAUTION);

        when(priorityClassificationService.classify(discovered))
                .thenReturn(new BusinessPriorityClassificationService.PriorityClassification(
                        BusinessPriority.MEDIUM,
                        "Updated business assessment."
                ));

        apiInventoryService.synchronizeEndpoints(
                application,
                List.of(discovered)
        );

        assertEquals("Updated product summary", existingEndpoint.getSummary());
        assertEquals("getProducts", existingEndpoint.getOperationId());
        assertEquals(ApiEndpointStatus.ACTIVE, existingEndpoint.getStatus());
        assertEquals(ApiSafetyLevel.CAUTION, existingEndpoint.getSafetyLevel());

        assertEquals(
                BusinessPriority.MEDIUM,
                existingEndpoint.getBusinessPriority()
        );

        assertEquals(
                "Updated business assessment.",
                existingEndpoint.getPriorityExplanation()
        );

        verify(safetyClassificationService).classify(discovered);
        verify(priorityClassificationService).classify(discovered);

        verify(apiEndpointRepository).saveAll(
                argThat(endpoints -> {
                    int count = 0;

                    for (ApiEndpoint endpoint : endpoints) {
                        if (endpoint.getPath().equals("/api/products")
                                && endpoint.getHttpMethod().equals("GET")) {
                            count++;
                        }
                    }

                    return count == 1;
                })
        );
    }

    @Test
    void shouldMarkMissingEndpointAsInactive() {

        ApiEndpoint existingEndpoint = new ApiEndpoint(
                application,
                "/api/products",
                "GET",
                "Get products",
                "getProducts"
        );

        when(apiEndpointRepository.findByApplication_Id(1L))
                .thenReturn(List.of(existingEndpoint));

        apiInventoryService.synchronizeEndpoints(
                application,
                List.of()
        );

        assertEquals(
                ApiEndpointStatus.INACTIVE,
                existingEndpoint.getStatus()
        );

        verifyNoInteractions(safetyClassificationService);
        verifyNoInteractions(priorityClassificationService);

        verify(apiEndpointRepository).saveAll(
                argThat(endpoints -> {
                    for (ApiEndpoint endpoint : endpoints) {
                        if (endpoint == existingEndpoint) {
                            return true;
                        }
                    }

                    return false;
                })
        );
    }

    @Test
    void shouldReactivatePreviouslyInactiveEndpoint() {

        ApiEndpoint existingEndpoint = new ApiEndpoint(
                application,
                "/api/products",
                "GET",
                "Old summary",
                "oldOperation"
        );

        existingEndpoint.markInactive();

        when(apiEndpointRepository.findByApplication_Id(1L))
                .thenReturn(List.of(existingEndpoint));

        DiscoveredEndpoint discovered = new DiscoveredEndpoint(
                "/api/products",
                "GET",
                "Updated summary",
                "getProducts"
        );

        when(safetyClassificationService.classify(discovered))
                .thenReturn(ApiSafetyLevel.SAFE);

        when(priorityClassificationService.classify(discovered))
                .thenReturn(new BusinessPriorityClassificationService.PriorityClassification(
                        BusinessPriority.HIGH,
                        "Core business operation detected."
                ));

        apiInventoryService.synchronizeEndpoints(
                application,
                List.of(discovered)
        );

        assertEquals(ApiEndpointStatus.ACTIVE, existingEndpoint.getStatus());
        assertEquals("Updated summary", existingEndpoint.getSummary());
        assertEquals("getProducts", existingEndpoint.getOperationId());
        assertEquals(ApiSafetyLevel.SAFE, existingEndpoint.getSafetyLevel());

        assertEquals(
                BusinessPriority.HIGH,
                existingEndpoint.getBusinessPriority()
        );

        assertEquals(
                "Core business operation detected.",
                existingEndpoint.getPriorityExplanation()
        );

        assertNotNull(existingEndpoint.getLastDiscoveredAt());

        verify(safetyClassificationService).classify(discovered);
        verify(priorityClassificationService).classify(discovered);

        verify(apiEndpointRepository).saveAll(any());
    }

    @Test
    void shouldRetrieveApplicationEndpointsAfterAccessValidation() {

        ApiEndpoint endpoint = new ApiEndpoint(
                application,
                "/api/products",
                "GET",
                "Get products",
                "getProducts"
        );

        when(applicationService.getApplicationById(1L))
                .thenReturn(application);

        when(apiEndpointRepository.findByApplication_Id(1L))
                .thenReturn(List.of(endpoint));

        List<ApiEndpoint> result =
                apiInventoryService.getApplicationEndpoints(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("/api/products", result.get(0).getPath());

        verify(applicationService).getApplicationById(1L);

        verify(apiEndpointRepository)
                .findByApplication_Id(1L);
    }

    @Test
    void shouldNotRetrieveEndpointsWhenAccessIsDenied() {

        when(applicationService.getApplicationById(1L))
                .thenThrow(
                        new AccessDeniedException(
                                "You are not allowed to access this application."
                        )
                );

        assertThrows(
                AccessDeniedException.class,
                () -> apiInventoryService.getApplicationEndpoints(1L)
        );

        verify(applicationService).getApplicationById(1L);

        verifyNoInteractions(apiEndpointRepository);
    }
}
