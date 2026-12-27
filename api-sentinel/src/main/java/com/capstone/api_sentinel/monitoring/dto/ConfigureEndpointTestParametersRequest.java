
package com.capstone.api_sentinel.monitoring.dto;

import java.util.Map;

public class ConfigureEndpointTestParametersRequest {

    private Map<String, String> parameters;

    public ConfigureEndpointTestParametersRequest() {
    }

    public Map<String, String> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, String> parameters) {
        this.parameters = parameters;
    }
}
