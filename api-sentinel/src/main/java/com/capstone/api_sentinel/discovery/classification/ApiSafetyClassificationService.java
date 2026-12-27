
package com.capstone.api_sentinel.discovery.classification;

import com.capstone.api_sentinel.discovery.entity.ApiSafetyLevel;
import com.capstone.api_sentinel.discovery.parser.OpenApiParser.DiscoveredEndpoint;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ApiSafetyClassificationService {

    public ApiSafetyLevel classify(DiscoveredEndpoint endpoint) {

        String method = endpoint.httpMethod()
                .toUpperCase(Locale.ROOT);

        // Destructive operations must not be called automatically.
        if (method.equals("DELETE") || method.equals("TRACE")) {
            return ApiSafetyLevel.RESTRICTED;
        }

        // Deprecated operations require additional caution.
        if (endpoint.deprecated()) {
            return ApiSafetyLevel.CAUTION;
        }

        return switch (method) {

            // Generally read-only operations.
            case "GET", "HEAD", "OPTIONS" ->
                    ApiSafetyLevel.SAFE;

            // Operations that may modify data or cause side effects.
            case "POST", "PUT", "PATCH" ->
                    ApiSafetyLevel.CAUTION;

            // Unknown or unsupported methods fail safely.
            default -> ApiSafetyLevel.CAUTION;
        };
    }
}
