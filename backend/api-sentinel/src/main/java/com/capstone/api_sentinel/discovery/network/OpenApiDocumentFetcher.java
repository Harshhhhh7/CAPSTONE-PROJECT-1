
package com.capstone.api_sentinel.discovery.network;

import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.HttpEntity;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class OpenApiDocumentFetcher {

    private static final int MAX_RESPONSE_SIZE = 2 * 1024 * 1024;

    private final PinnedHttpClientFactory httpClientFactory =
            new PinnedHttpClientFactory();

    public String fetch(
            URI targetUri,
            List<InetAddress> validatedAddresses)
            throws IOException {

        if (targetUri == null) {
            throw new IllegalArgumentException(
                    "Target URI must not be null"
            );
        }

        if (validatedAddresses == null ||
                validatedAddresses.isEmpty()) {

            throw new IllegalArgumentException(
                    "Validated IP addresses are required"
            );
        }

        HttpGet request = new HttpGet(targetUri);

        request.setHeader("Accept", "application/json");
        request.setHeader("User-Agent", "API-Sentinel/1.0");

        try (CloseableHttpClient client =
                     httpClientFactory.createClient(
                             targetUri.getHost(),
                             validatedAddresses
                     )) {

            return client.execute(
                    request,
                    response -> {

                        HttpEntity entity = response.getEntity();

                        return processResponse(
                                response.getCode(),
                                entity == null
                                        ? null
                                        : entity.getContentType(),
                                entity == null
                                        ? null
                                        : entity.getContent()
                        );
                    }
            );
        }
    }

    byte[] readBounded(InputStream inputStream) throws IOException {

        try (InputStream input = inputStream;
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            byte[] buffer = new byte[8192];

            int bytesRead;
            int totalBytes = 0;

            while ((bytesRead = input.read(buffer)) != -1) {

                totalBytes += bytesRead;

                if (totalBytes > MAX_RESPONSE_SIZE) {
                    throw new IOException(
                            "OpenAPI document exceeds 2 MB limit"
                    );
                }

                output.write(buffer, 0, bytesRead);
            }

            return output.toByteArray();
        }
    }

    String processResponse(
            int statusCode,
            String contentType,
            InputStream responseBody) throws IOException {

        // Validate HTTP status.
        if (statusCode != 200) {
            throw new IOException(
                    "OpenAPI endpoint returned HTTP status: " + statusCode
            );
        }

        // Validate response body.
        if (responseBody == null) {
            throw new IOException(
                    "OpenAPI response body is empty"
            );
        }

        // Validate content type.
        if (contentType == null ||
                contentType.isBlank()) {

            throw new IOException(
                    "Response content type is missing"
            );
        }

        String mimeType = contentType
                .split(";", 2)[0]
                .trim();

        if (!mimeType.equalsIgnoreCase("application/json")
                && !mimeType.equalsIgnoreCase("application/openapi+json")
                && !mimeType.equalsIgnoreCase(
                "application/vnd.oai.openapi+json")) {

            throw new IOException(
                    "OpenAPI endpoint did not return JSON"
            );
        }

        // Read response with the 2 MB safety limit.
        byte[] responseBytes = readBounded(responseBody);

        if (responseBytes.length == 0) {
            throw new IOException(
                    "OpenAPI response body is empty"
            );
        }

        return new String(
                responseBytes,
                StandardCharsets.UTF_8
        );
    }
}
