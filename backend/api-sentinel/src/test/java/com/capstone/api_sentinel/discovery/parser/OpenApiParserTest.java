
package com.capstone.api_sentinel.discovery.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OpenApiParserTest {

    private OpenApiParser openApiParser;

    @BeforeEach
    void setUp() {
        openApiParser = new OpenApiParser(new ObjectMapper());
    }

    @Test
    void shouldExtractEndpointsFromOpenApiJson() throws IOException {

        String openApiJson = """
                {
                  "openapi": "3.1.0",
                  "paths": {
                    "/api/products": {
                      "get": {
                        "summary": "Get all products",
                        "operationId": "getAllProducts"
                      }
                    },
                    "/api/orders": {
                      "post": {
                        "summary": "Create an order",
                        "operationId": "createOrder"
                      }
                    }
                  }
                }
                """;

        List<OpenApiParser.DiscoveredEndpoint> endpoints =
                openApiParser.parse(openApiJson);

        assertEquals(2, endpoints.size());

        assertEquals("/api/products", endpoints.get(0).path());
        assertEquals("GET", endpoints.get(0).httpMethod());
        assertEquals("Get all products", endpoints.get(0).summary());
        assertEquals("getAllProducts", endpoints.get(0).operationId());

        assertEquals("/api/orders", endpoints.get(1).path());
        assertEquals("POST", endpoints.get(1).httpMethod());
        assertEquals("Create an order", endpoints.get(1).summary());
        assertEquals("createOrder", endpoints.get(1).operationId());
    }

    @Test
    void shouldIgnoreNonHttpMethodProperties() throws IOException {

        String openApiJson = """
                {
                  "paths": {
                    "/api/products": {
                      "parameters": [],
                      "summary": "Product operations",
                      "get": {
                        "summary": "Get products",
                        "operationId": "getProducts"
                      }
                    }
                  }
                }
                """;

        List<OpenApiParser.DiscoveredEndpoint> endpoints =
                openApiParser.parse(openApiJson);

        assertEquals(1, endpoints.size());
        assertEquals("GET", endpoints.get(0).httpMethod());
    }


    @Test
    void shouldExtractDeprecatedMetadata() throws IOException {

        String openApiJson = """
            {
              "paths": {
                "/api/old-products": {
                  "get": {
                    "summary": "Get old products",
                    "operationId": "getOldProducts",
                    "deprecated": true
                  }
                }
              }
            }
            """;

        List<OpenApiParser.DiscoveredEndpoint> endpoints =
                openApiParser.parse(openApiJson);

        assertEquals(1, endpoints.size());
        assertTrue(endpoints.get(0).deprecated());
    }

    @Test
    void shouldExtractTagsMetadata() throws IOException {

        String openApiJson = """
            {
              "paths": {
                "/api/products": {
                  "get": {
                    "summary": "Get products",
                    "operationId": "getProducts",
                    "tags": ["Products", "Catalog"]
                  }
                }
              }
            }
            """;

        List<OpenApiParser.DiscoveredEndpoint> endpoints =
                openApiParser.parse(openApiJson);

        assertEquals(1, endpoints.size());

        assertEquals(
                List.of("Products", "Catalog"),
                endpoints.get(0).tags()
        );
    }

}
