
package com.capstone.api_sentinel.discovery.service;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.discovery.network.OpenApiDocumentFetcher;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser;
import com.capstone.api_sentinel.discovery.security.TargetUrlValidator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;

import java.net.InetAddress;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DiscoveryServiceTest {

    private ApplicationService applicationService;
    private TargetUrlValidator targetUrlValidator;
    private OpenApiDocumentFetcher documentFetcher;
    private OpenApiParser openApiParser;
    private ApiInventoryService apiInventoryService;

    private DiscoveryService discoveryService;

    private Application application;

    @BeforeEach
    void setUp() {

        applicationService = mock(ApplicationService.class);
        targetUrlValidator = mock(TargetUrlValidator.class);
        documentFetcher = mock(OpenApiDocumentFetcher.class);
        openApiParser = mock(OpenApiParser.class);
        apiInventoryService = mock(ApiInventoryService.class);

        discoveryService = new DiscoveryService(
                applicationService,
                targetUrlValidator,
                documentFetcher,
                openApiParser,
                apiInventoryService
        );

        application = mock(Application.class);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.ACTIVE);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(LocalDateTime.now());

        when(application.getBaseUrl())
                .thenReturn("https://api.example.com/");
    }

    @Test
    void shouldDiscoverEndpointsForActiveAuthorizedApplication()
            throws Exception {

        Long applicationId = 1L;

        URI baseUri = URI.create("https://api.example.com/");
        URI openApiUri = URI.create(
                "https://api.example.com/v3/api-docs"
        );

        String openApiJson = """
                {
                  "openapi": "3.0.0",
                  "paths": {
                    "/products": {
                      "get": {
                        "summary": "Get products"
                      }
                    }
                  }
                }
                """;

        InetAddress address =
                InetAddress.getByAddress(
                        new byte[]{93, (byte) 184, (byte) 216, 34}
                );

        List<InetAddress> addresses = List.of(address);

        List<OpenApiParser.DiscoveredEndpoint> discoveredEndpoints =
                List.of(
                        new OpenApiParser.DiscoveredEndpoint(
                                "/products",
                                "GET",
                                "Get products",
                                ""
                        )
                );

        when(applicationService.getApplicationById(applicationId))
                .thenReturn(application);

        when(targetUrlValidator.validateUrl(
                "https://api.example.com/"
        )).thenReturn(baseUri);

        when(targetUrlValidator.validateDestination(openApiUri))
                .thenReturn(addresses);

        when(documentFetcher.fetch(openApiUri, addresses))
                .thenReturn(openApiJson);

        when(openApiParser.parse(openApiJson))
                .thenReturn(discoveredEndpoints);

        List<OpenApiParser.DiscoveredEndpoint> result =
                discoveryService.discover(applicationId);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("/products", result.get(0).path());
        assertEquals("GET", result.get(0).httpMethod());

        verify(applicationService)
                .getApplicationById(applicationId);

        verify(documentFetcher)
                .fetch(openApiUri, addresses);

        verify(openApiParser)
                .parse(openApiJson);

        verify(apiInventoryService)
                .synchronizeEndpoints(application, result);
    }

    @Test
    void shouldRejectInactiveApplication() {

        when(applicationService.getApplicationById(1L))
                .thenReturn(application);

        when(application.getStatus())
                .thenReturn(ApplicationStatus.PAUSED);

        assertThrows(
                IllegalStateException.class,
                () -> discoveryService.discover(1L)
        );

        verifyNoInteractions(
                targetUrlValidator,
                documentFetcher,
                openApiParser,
                apiInventoryService
        );
    }

    @Test
    void shouldRejectApplicationWithoutAuthorization() {

        when(applicationService.getApplicationById(1L))
                .thenReturn(application);

        when(application.getAuthorizationConfirmedAt())
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> discoveryService.discover(1L)
        );

        verifyNoInteractions(
                targetUrlValidator,
                documentFetcher,
                openApiParser,
                apiInventoryService
        );
    }

    @Test
    void shouldPropagateAccessDeniedException() {

        when(applicationService.getApplicationById(1L))
                .thenThrow(
                        new AccessDeniedException(
                                "You are not allowed to access this application."
                        )
                );

        assertThrows(
                AccessDeniedException.class,
                () -> discoveryService.discover(1L)
        );

        verifyNoInteractions(
                targetUrlValidator,
                documentFetcher,
                openApiParser,
                apiInventoryService
        );
    }
}
