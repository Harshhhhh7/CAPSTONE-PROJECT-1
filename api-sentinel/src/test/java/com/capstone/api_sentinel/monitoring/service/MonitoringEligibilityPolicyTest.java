
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MonitoringEligibilityPolicyTest {

    private MonitoringEligibilityPolicy eligibilityPolicy;
    private ApiEndpoint endpoint;

    @BeforeEach
    void setUp() {

        eligibilityPolicy = new MonitoringEligibilityPolicy();

        endpoint = mock(ApiEndpoint.class);

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.ACTIVE);

        when(endpoint.getSafetyLevel())
                .thenReturn(ApiSafetyLevel.SAFE);

        when(endpoint.getHttpMethod())
                .thenReturn("GET");

        when(endpoint.getPath())
                .thenReturn("/health");
    }

    @Test
    void shouldAllowSafeGetEndpoint() {

        assertTrue(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldAllowCautionGetEndpoint() {

        when(endpoint.getSafetyLevel())
                .thenReturn(ApiSafetyLevel.CAUTION);

        assertTrue(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldAllowHeadEndpoint() {

        when(endpoint.getHttpMethod())
                .thenReturn("HEAD");

        assertTrue(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldAllowLowercaseHttpMethod() {

        when(endpoint.getHttpMethod())
                .thenReturn("get");

        assertTrue(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldAllowHttpMethodWithSurroundingSpaces() {

        when(endpoint.getHttpMethod())
                .thenReturn(" GET ");

        assertTrue(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectNullEndpoint() {

        assertFalse(eligibilityPolicy.isEligible(null));
    }

    @Test
    void shouldRejectInactiveEndpoint() {

        when(endpoint.getStatus())
                .thenReturn(ApiEndpointStatus.INACTIVE);

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectRestrictedEndpoint() {

        when(endpoint.getSafetyLevel())
                .thenReturn(ApiSafetyLevel.RESTRICTED);

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectEndpointWithoutSafetyClassification() {

        when(endpoint.getSafetyLevel())
                .thenReturn(null);

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectPostEndpoint() {

        when(endpoint.getHttpMethod())
                .thenReturn("POST");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectPutEndpoint() {

        when(endpoint.getHttpMethod())
                .thenReturn("PUT");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectPatchEndpoint() {

        when(endpoint.getHttpMethod())
                .thenReturn("PATCH");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectDeleteEndpoint() {

        when(endpoint.getHttpMethod())
                .thenReturn("DELETE");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectNullHttpMethod() {

        when(endpoint.getHttpMethod())
                .thenReturn(null);

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectBlankHttpMethod() {

        when(endpoint.getHttpMethod())
                .thenReturn(" ");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectParameterizedPath() {

        when(endpoint.getPath())
                .thenReturn("/api/products/{id}");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectPathWithClosingParameterBrace() {

        when(endpoint.getPath())
                .thenReturn("/api/products/id}");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectNullPath() {

        when(endpoint.getPath())
                .thenReturn(null);

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }

    @Test
    void shouldRejectBlankPath() {

        when(endpoint.getPath())
                .thenReturn(" ");

        assertFalse(eligibilityPolicy.isEligible(endpoint));
    }
}
