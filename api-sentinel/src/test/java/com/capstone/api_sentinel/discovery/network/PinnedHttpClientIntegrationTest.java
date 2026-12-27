
package com.capstone.api_sentinel.discovery.network;

import com.sun.net.httpserver.HttpServer;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class PinnedHttpClientIntegrationTest {

    @Test
    void shouldConnectUsingValidatedPinnedAddress() throws Exception {

        // Start a local HTTP server on an available port.
        HttpServer server = HttpServer.create(
                new InetSocketAddress(
                        InetAddress.getByName("127.0.0.1"),
                        0
                ),
                0
        );

        AtomicBoolean requestReceived = new AtomicBoolean(false);

        server.createContext("/", exchange -> {

            requestReceived.set(true);

            byte[] response =
                    "pinned-ok".getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(200, response.length);

            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });

        server.start();

        try {
            int port = server.getAddress().getPort();

            // This is the exact IP approved for the test connection.
            InetAddress approvedAddress =
                    InetAddress.getByAddress(
                            new byte[]{127, 0, 0, 1}
                    );

            PinnedHttpClientFactory factory =
                    new PinnedHttpClientFactory();

            try (CloseableHttpClient client =
                         factory.createClient(
                                 "api.example.test",
                                 List.of(approvedAddress)
                         )) {

                HttpGet request = new HttpGet(
                        "http://api.example.test:" + port + "/"
                );

                String response = client.execute(
                        request,
                        httpResponse -> {

                            assertEquals(
                                    200,
                                    httpResponse.getCode()
                            );

                            return EntityUtils.toString(
                                    httpResponse.getEntity()
                            );
                        }
                );

                assertEquals("pinned-ok", response);

                assertTrue(
                        requestReceived.get(),
                        "Local server should receive the HTTP request"
                );
            }

        } finally {
            server.stop(0);
        }
    }
}
