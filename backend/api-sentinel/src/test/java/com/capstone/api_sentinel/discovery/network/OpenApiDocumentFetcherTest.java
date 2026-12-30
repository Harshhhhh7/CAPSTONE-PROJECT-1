
package com.capstone.api_sentinel.discovery.network;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpenApiDocumentFetcherTest {

    private OpenApiDocumentFetcher fetcher;

    @BeforeEach
    void setUp() {
        fetcher = new OpenApiDocumentFetcher();
    }

    // Existing bounded response reader tests

    @Test
    void shouldReadInputStreamSuccessfully() throws IOException {

        String content = "{\"openapi\":\"3.1.0\"}";

        byte[] result = fetcher.readBounded(
                new ByteArrayInputStream(
                        content.getBytes(StandardCharsets.UTF_8)
                )
        );

        assertArrayEquals(
                content.getBytes(StandardCharsets.UTF_8),
                result
        );
    }

    @Test
    void shouldReadEmptyInputStream() throws IOException {

        byte[] result = fetcher.readBounded(
                new ByteArrayInputStream(new byte[0])
        );

        assertEquals(0, result.length);
    }

    @Test
    void shouldRejectResponseLargerThanLimit() {

        byte[] largeContent = new byte[(2 * 1024 * 1024) + 1];

        assertThrows(
                IOException.class,
                () -> fetcher.readBounded(
                        new ByteArrayInputStream(largeContent)
                )
        );
    }

    @Test
    void shouldReadResponseWithinSizeLimit() throws IOException {

        byte[] content = "OpenAPI document".getBytes(
                StandardCharsets.UTF_8
        );

        byte[] result = fetcher.readBounded(
                new ByteArrayInputStream(content)
        );

        assertArrayEquals(content, result);
    }

    // HTTP response validation tests

    @Test
    void shouldAcceptSuccessfulJsonResponse() throws IOException {

        String json = "{\"openapi\":\"3.1.0\"}";

        String result = fetcher.processResponse(
                200,
                "application/json",
                new ByteArrayInputStream(
                        json.getBytes(StandardCharsets.UTF_8)
                )
        );

        assertEquals(json, result);
    }

    @Test
    void shouldRejectNotFoundResponse() {

        assertThrows(
                IOException.class,
                () -> fetcher.processResponse(
                        404,
                        "application/json",
                        new ByteArrayInputStream(
                                "{}".getBytes(StandardCharsets.UTF_8)
                        )
                )
        );
    }

    @Test
    void shouldRejectServerErrorResponse() {

        assertThrows(
                IOException.class,
                () -> fetcher.processResponse(
                        500,
                        "application/json",
                        new ByteArrayInputStream(
                                "{}".getBytes(StandardCharsets.UTF_8)
                        )
                )
        );
    }

    @Test
    void shouldRejectHtmlResponse() {

        assertThrows(
                IOException.class,
                () -> fetcher.processResponse(
                        200,
                        "text/html",
                        new ByteArrayInputStream(
                                "<html></html>".getBytes(StandardCharsets.UTF_8)
                        )
                )
        );
    }

    @Test
    void shouldRejectMissingResponseBody() {

        assertThrows(
                IOException.class,
                () -> fetcher.processResponse(
                        200,
                        "application/json",
                        null
                )
        );
    }
    @Test
    void shouldRejectEmptyJsonResponse() {

        assertThrows(
                IOException.class,
                () -> fetcher.processResponse(
                        200,
                        "application/json",
                        new ByteArrayInputStream(new byte[0])
                )
        );
    }
    @Test
    void shouldAcceptOpenApiJsonContentType() throws IOException {

        String json = "{\"openapi\":\"3.1.0\"}";

        String result = fetcher.processResponse(
                200,
                "application/openapi+json",
                new ByteArrayInputStream(
                        json.getBytes(StandardCharsets.UTF_8)
                )
        );

        assertEquals(json, result);
    }
}
