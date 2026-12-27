
package com.capstone.api_sentinel.discovery.classification;

import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiSafetyClassificationServiceTest {

    private ApiSafetyClassificationService classificationService;

    @BeforeEach
    void setUp() {
        classificationService = new ApiSafetyClassificationService();
    }

    @Test
    void shouldClassifyGetAsSafe() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/products",
                "GET",
                "Get products",
                "getProducts"
        );

        assertEquals(
                ApiSafetyLevel.SAFE,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyPostAsCaution() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/orders",
                "POST",
                "Create order",
                "createOrder"
        );

        assertEquals(
                ApiSafetyLevel.CAUTION,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyPutAsCaution() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/products/10",
                "PUT",
                "Update product",
                "updateProduct"
        );

        assertEquals(
                ApiSafetyLevel.CAUTION,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyPatchAsCaution() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/products/10",
                "PATCH",
                "Update product details",
                "patchProduct"
        );

        assertEquals(
                ApiSafetyLevel.CAUTION,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyDeleteAsRestricted() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/products/10",
                "DELETE",
                "Delete product",
                "deleteProduct"
        );

        assertEquals(
                ApiSafetyLevel.RESTRICTED,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyDeprecatedGetAsCaution() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/old-products",
                "GET",
                "Get old products",
                "getOldProducts",
                true,
                List.of("Legacy")
        );

        assertEquals(
                ApiSafetyLevel.CAUTION,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyHeadAsSafe() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/products",
                "HEAD",
                "Check products resource",
                "checkProducts"
        );

        assertEquals(
                ApiSafetyLevel.SAFE,
                classificationService.classify(endpoint)
        );
    }

    @Test
    void shouldClassifyTraceAsRestricted() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/diagnostics",
                "TRACE",
                "Trace request",
                "traceRequest"
        );

        assertEquals(
                ApiSafetyLevel.RESTRICTED,
                classificationService.classify(endpoint)
        );
    }
}
