
package com.capstone.api_sentinel.monitoring.network;

import com.capstone.api_sentinel.discovery.security.TargetUrlValidator;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EndpointHealthCheckerTest {

    @Mock
    private TargetUrlValidator targetUrlValidator;

    private EndpointHealthChecker healthChecker;
    private HttpServer server;
    private AtomicInteger responseStatus;
    private URI targetUri;

    @BeforeEach
    void setUp() throws Exception {

        healthChecker = new EndpointHealthChecker(targetUrlValidator);

        responseStatus = new AtomicInteger(200);

        server = HttpServer.create(
                new InetSocketAddress(
                        InetAddress.getByName("127.0.0.1"), 0
                ),
                0
        );

        server.createContext("/health", exchange -> {
            exchange.sendResponseHeaders(responseStatus.get(), -1);
            exchange.close();
        });

        server.start();

        targetUri = URI.create(
                "http://127.0.0.1:"
                        + server.getAddress().getPort()
                        + "/health"
        );
    }

    private void configureValidator() throws Exception {

        when(targetUrlValidator.validateUrl(anyString()))
                .thenAnswer(invocation ->
                        URI.create(invocation.getArgument(0)));

        when(targetUrlValidator.validateDestination(any(URI.class)))
                .thenReturn(List.of(
                        InetAddress.getByName("127.0.0.1")
                ));
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void shouldReturnSuccessForHttp200() throws Exception {

        configureValidator();

        responseStatus.set(200);

        EndpointHealthChecker.HealthCheckOutcome outcome =
                healthChecker.check(targetUri, "GET");

        assertEquals(MonitoringStatus.SUCCESS, outcome.status());
        assertEquals(200, outcome.httpStatusCode());
        assertNotNull(outcome.responseTimeMs());
        assertTrue(outcome.responseTimeMs() >= 0);
        assertNull(outcome.errorMessage());
    }

    @Test
    void shouldReturnHttpErrorForHttp500() throws Exception {

        configureValidator();

        responseStatus.set(500);

        EndpointHealthChecker.HealthCheckOutcome outcome =
                healthChecker.check(targetUri, "GET");

        assertEquals(MonitoringStatus.HTTP_ERROR, outcome.status());
        assertEquals(500, outcome.httpStatusCode());
        assertNotNull(outcome.errorMessage());
    }

    @Test
    void shouldSupportHeadRequests() throws Exception {

        configureValidator();

        responseStatus.set(200);

        EndpointHealthChecker.HealthCheckOutcome outcome =
                healthChecker.check(targetUri, "HEAD");

        assertEquals(MonitoringStatus.SUCCESS, outcome.status());
        assertEquals(200, outcome.httpStatusCode());
    }

    @Test
    void shouldRejectPostRequests() {

        assertThrows(
                IllegalArgumentException.class,
                () -> healthChecker.check(targetUri, "POST")
        );
    }

    @Test
    void shouldRejectNullUri() {

        assertThrows(
                IllegalArgumentException.class,
                () -> healthChecker.check(null, "GET")
        );
    }

    @Test
    void shouldRejectNullHttpMethod() {

        assertThrows(
                IllegalArgumentException.class,
                () -> healthChecker.check(targetUri, null)
        );
    }
}
