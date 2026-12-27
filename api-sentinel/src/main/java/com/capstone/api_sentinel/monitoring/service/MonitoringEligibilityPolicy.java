
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.entity.ApiEndpointStatus;
import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MonitoringEligibilityPolicy {

    private static final Pattern PLACEHOLDER_PATTERN =
            Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*)}");

    private static final Pattern VALUE_PATTERN =
            Pattern.compile("[A-Za-z0-9._~-]+");

    public boolean isEligible(ApiEndpoint endpoint) {
        return getIneligibilityReason(endpoint) == null;
    }

    public String getIneligibilityReason(ApiEndpoint endpoint) {

        if (endpoint == null) {
            return "Endpoint information is unavailable.";
        }

        if (endpoint.getStatus() != ApiEndpointStatus.ACTIVE) {
            return "Endpoint is not active.";
        }

        ApiSafetyLevel safetyLevel = endpoint.getSafetyLevel();

        if (safetyLevel != ApiSafetyLevel.SAFE
                && safetyLevel != ApiSafetyLevel.CAUTION) {
            return "Endpoint safety level does not permit automatic monitoring.";
        }

        String method = endpoint.getHttpMethod();

        if (method == null || method.isBlank()) {
            return "HTTP method is missing.";
        }

        method = method.trim();

        if (!method.equalsIgnoreCase("GET")
                && !method.equalsIgnoreCase("HEAD")) {
            return "HTTP method " + method
                    + " is not supported for automatic monitoring. Only GET and HEAD are allowed.";
        }

        String path = endpoint.getPath();

        if (path == null || path.isBlank()) {
            return "Endpoint path is missing.";
        }

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(path);
        Set<String> requiredParameters = new LinkedHashSet<>();

        while (matcher.find()) {
            requiredParameters.add(matcher.group(1));
        }

        String remainingPath = PLACEHOLDER_PATTERN.matcher(path).replaceAll("");

        if (remainingPath.contains("{") || remainingPath.contains("}")) {
            return "Endpoint path contains malformed path parameters.";
        }

        if (requiredParameters.isEmpty()) {
            return null;
        }

        Map<String, String> configuredParameters =
                endpoint.getTestParameters();

        if (configuredParameters == null || configuredParameters.isEmpty()) {
            return "Endpoint contains path parameters. Configure test values before monitoring.";
        }

        for (String requiredParameter : requiredParameters) {

            String value = configuredParameters.get(requiredParameter);

            if (value == null || value.isBlank()) {
                return "Test value is missing for parameter: " + requiredParameter;
            }

            if (!VALUE_PATTERN.matcher(value).matches()) {
                return "Test value is invalid for parameter: " + requiredParameter;
            }
        }

        if (!requiredParameters.equals(configuredParameters.keySet())) {
            return "Configured test parameters do not match the endpoint path.";
        }

        return null;
    }
}
