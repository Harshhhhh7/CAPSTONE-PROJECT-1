
package com.capstone.api_sentinel.discovery.parser;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class OpenApiParser {

    private final ObjectMapper objectMapper;

    public OpenApiParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<DiscoveredEndpoint> parse(String openApiJson)
            throws IOException {

        JsonNode root = objectMapper.readTree(openApiJson);
        JsonNode paths = root.path("paths");

        List<DiscoveredEndpoint> endpoints = new ArrayList<>();

        for (String path : paths.propertyNames()) {

            JsonNode methods = paths.path(path);

            for (String method : methods.propertyNames()) {

                if (!isHttpMethod(method)) {
                    continue;
                }

                JsonNode operation = methods.path(method);

                String summary = operation.path("summary").asText();
                String operationId =
                        operation.path("operationId").asText();

                boolean deprecated =
                        operation.path("deprecated").asBoolean(false);

                List<String> tags = new ArrayList<>();

                JsonNode tagsNode = operation.path("tags");

                if (tagsNode.isArray()) {
                    for (JsonNode tag : tagsNode) {

                        String tagName = tag.asText();

                        if (!tagName.isBlank()) {
                            tags.add(tagName);
                        }
                    }
                }

                endpoints.add(new DiscoveredEndpoint(
                        path,
                        method.toUpperCase(Locale.ROOT),
                        summary,
                        operationId,
                        deprecated,
                        tags
                ));
            }
        }

        return endpoints;
    }

    private boolean isHttpMethod(String method) {
        return switch (method.toLowerCase(Locale.ROOT)) {
            case "get", "post", "put", "patch", "delete",
                 "options", "head", "trace" -> true;
            default -> false;
        };
    }

    public record DiscoveredEndpoint(
            String path,
            String httpMethod,
            String summary,
            String operationId,
            boolean deprecated,
            List<String> tags
    ) {

        // Preserve compatibility with existing four-argument usages.
        public DiscoveredEndpoint(
                String path,
                String httpMethod,
                String summary,
                String operationId
        ) {
            this(
                    path,
                    httpMethod,
                    summary,
                    operationId,
                    false,
                    List.of()
            );
        }
    }
}
