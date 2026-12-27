
package com.capstone.api_sentinel.monitoring.service;

import com.capstone.api_sentinel.application.service.ApplicationService;
import com.capstone.api_sentinel.common.exception.ResourceNotFoundException;
import com.capstone.api_sentinel.discovery.entity.ApiEndpoint;
import com.capstone.api_sentinel.discovery.repository.ApiEndpointRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EndpointTestParameterService {

    private static final Pattern PLACEHOLDER_PATTERN =
            Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*)}");

    private static final Pattern PARAMETER_NAME_PATTERN =
            Pattern.compile("[A-Za-z][A-Za-z0-9_]*");

    /*
     * Only safe path-segment characters are accepted.
     * Slashes, spaces, query strings and fragments are rejected.
     */
    private static final Pattern PARAMETER_VALUE_PATTERN =
            Pattern.compile("[A-Za-z0-9._~-]+");

    private static final int MAX_PARAMETERS = 10;
    private static final int MAX_VALUE_LENGTH = 500;

    private final ApiEndpointRepository apiEndpointRepository;
    private final ApplicationService applicationService;

    public EndpointTestParameterService(
            ApiEndpointRepository apiEndpointRepository,
            ApplicationService applicationService) {

        this.apiEndpointRepository = apiEndpointRepository;
        this.applicationService = applicationService;
    }

    /**
     * Configures test values for a parameterized GET or HEAD endpoint.
     *
     * The application ownership check is performed through ApplicationService.
     */
    @Transactional
    public Map<String, String> configureParameters(
            Long endpointId,
            Map<String, String> parameters) {

        if (endpointId == null || endpointId <= 0) {
            throw new IllegalArgumentException(
                    "A valid endpoint ID is required.");
        }

        ApiEndpoint endpoint = apiEndpointRepository.findById(endpointId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "API endpoint not found with ID: " + endpointId));

        Long applicationId = endpoint.getApplication().getId();

        // Verifies that the current user owns the application or is an admin.
        applicationService.getApplicationById(applicationId);

        String method = endpoint.getHttpMethod();

        if (method == null
                || !(method.equalsIgnoreCase("GET")
                || method.equalsIgnoreCase("HEAD"))) {

            throw new IllegalArgumentException(
                    "Test parameters can only be configured for GET or HEAD endpoints.");
        }

        Set<String> requiredParameters =
                extractParameterNames(endpoint.getPath());

        if (requiredParameters.isEmpty()) {
            throw new IllegalArgumentException(
                    "This endpoint does not contain path parameters.");
        }

        Map<String, String> normalizedParameters =
                validateAndNormalizeParameters(
                        requiredParameters,
                        parameters);

        endpoint.configureTestParameters(normalizedParameters);

        ApiEndpoint savedEndpoint =
                apiEndpointRepository.save(endpoint);

        return savedEndpoint.getTestParameters();
    }

    /**
     * Extracts unique placeholder names from an endpoint path.
     *
     * Example:
     * /api/users/{id}/orders/{orderId}
     *
     * Returns:
     * [id, orderId]
     */
    private Set<String> extractParameterNames(String path) {

        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException(
                    "Endpoint path is missing.");
        }

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(path);

        Set<String> parameterNames = new LinkedHashSet<>();

        while (matcher.find()) {

            String parameterName = matcher.group(1);

            if (!PARAMETER_NAME_PATTERN
                    .matcher(parameterName)
                    .matches()) {

                throw new IllegalArgumentException(
                        "Invalid path parameter name: " + parameterName);
            }

            // LinkedHashSet allows repeated placeholders without duplicates.
            parameterNames.add(parameterName);
        }

        // Remove valid placeholders and check for malformed braces.
        String remainingPath =
                PLACEHOLDER_PATTERN.matcher(path).replaceAll("");

        if (remainingPath.contains("{")
                || remainingPath.contains("}")) {

            throw new IllegalArgumentException(
                    "Endpoint path contains malformed path parameters.");
        }

        return parameterNames;
    }

    /**
     * Validates supplied values and returns a normalized map.
     */
    private Map<String, String> validateAndNormalizeParameters(
            Set<String> requiredParameters,
            Map<String, String> parameters) {

        if (parameters == null || parameters.isEmpty()) {
            throw new IllegalArgumentException(
                    "Test parameter values are required.");
        }

        if (parameters.size() > MAX_PARAMETERS) {
            throw new IllegalArgumentException(
                    "A maximum of " + MAX_PARAMETERS
                            + " test parameters is allowed.");
        }

        // Check that every required placeholder has a supplied value.
        for (String requiredParameter : requiredParameters) {

            if (!parameters.containsKey(requiredParameter)) {
                throw new IllegalArgumentException(
                        "Missing test value for parameter: "
                                + requiredParameter);
            }
        }

        Map<String, String> normalizedParameters =
                new LinkedHashMap<>();

        for (Map.Entry<String, String> entry
                : parameters.entrySet()) {

            String name = entry.getKey();
            String value = entry.getValue();

            // Reject unexpected parameter names.
            if (name == null
                    || !requiredParameters.contains(name)) {

                throw new IllegalArgumentException(
                        "Unexpected test parameter: " + name);
            }

            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(
                        "Test value cannot be empty for parameter: "
                                + name);
            }

            // Normalize whitespace before storing.
            value = value.trim();

            if (value.length() > MAX_VALUE_LENGTH) {
                throw new IllegalArgumentException(
                        "Test value exceeds "
                                + MAX_VALUE_LENGTH
                                + " characters for parameter: "
                                + name);
            }

            if (!PARAMETER_VALUE_PATTERN
                    .matcher(value)
                    .matches()) {

                throw new IllegalArgumentException(
                        "Invalid test value for parameter: "
                                + name
                                + ". Use letters, numbers, dots, "
                                + "hyphens, underscores or tildes only.");
            }

            normalizedParameters.put(name, value);
        }

        return normalizedParameters;
    }
}
