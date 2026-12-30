
package com.capstone.api_sentinel.discovery.classification;

import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BusinessPriorityClassificationServiceTest {

    private BusinessPriorityClassificationService service;

    @BeforeEach
    void setUp() {
        service = new BusinessPriorityClassificationService();
    }

    @Test
    void shouldClassifyPaymentEndpointAsCritical() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/payments",
                "POST",
                "Process customer payment",
                "processPayment"
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.CRITICAL, result.priority());
        assertFalse(result.explanation().isBlank());
    }

    @Test
    void shouldClassifyLoginEndpointAsCritical() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/auth/login",
                "POST",
                "User login",
                "loginUser"
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.CRITICAL, result.priority());
    }

    @Test
    void shouldClassifyOrderEndpointAsHigh() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/orders",
                "POST",
                "Create a new order",
                "createOrder"
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.HIGH, result.priority());
    }

    @Test
    void shouldClassifyReportEndpointAsLow() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/reports",
                "GET",
                "Get reports",
                "getReports"
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.LOW, result.priority());
    }

    @Test
    void shouldUseMediumForUnknownReadEndpoint() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/settings",
                "GET",
                "Get settings",
                "getSettings"
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.MEDIUM, result.priority());
    }

    @Test
    void shouldUseMediumForUnrecognizedWriteEndpoint() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/action",
                "POST",
                "Perform an action",
                "performAction"
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.MEDIUM, result.priority());
    }

    @Test
    void shouldUseTagsWhenClassifyingEndpoint() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/process",
                "POST",
                "Process request",
                "processRequest",
                false,
                java.util.List.of("Payments")
        );

        var result = service.classify(endpoint);

        assertEquals(BusinessPriority.CRITICAL, result.priority());
    }

    @Test
    void shouldReturnAnExplanationForEveryClassification() {

        DiscoveredEndpoint endpoint = new DiscoveredEndpoint(
                "/api/products",
                "GET",
                "Get products",
                "getProducts"
        );

        var result = service.classify(endpoint);

        assertNotNull(result.explanation());
        assertFalse(result.explanation().isBlank());
    }
}
