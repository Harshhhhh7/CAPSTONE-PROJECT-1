
package com.capstone.api_sentinel.monitoring.dto;

import java.util.Map;

public class ConfigureEndpointTestParametersResponse {

    private final String message;
    private final Map<String, String> parameters;

    public ConfigureEndpointTestParametersResponse(
            String message,
            Map<String, String> parameters) {

        this.message = message;
        this.parameters = Map.copyOf(parameters);
    }

    public String getMessage() {
        return message;
    }

    public Map<String, String> getParameters() {
        return parameters;
    }
}
