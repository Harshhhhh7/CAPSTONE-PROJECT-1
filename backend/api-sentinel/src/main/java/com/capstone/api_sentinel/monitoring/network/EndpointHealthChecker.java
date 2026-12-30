
package com.capstone.api_sentinel.monitoring.network;

import com.capstone.api_sentinel.discovery.network.PinnedHttpClientFactory;
import com.capstone.api_sentinel.discovery.security.TargetUrlValidator;
import com.capstone.api_sentinel.monitoring.entity.MonitoringStatus;

import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpHead;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.InetAddress;
import java.net.URI;
import java.util.List;
import java.util.Locale;

@Component
public class EndpointHealthChecker {

    private final TargetUrlValidator targetUrlValidator;
    private final PinnedHttpClientFactory httpClientFactory;

    public EndpointHealthChecker(
            TargetUrlValidator targetUrlValidator
    ) {
        this.targetUrlValidator = targetUrlValidator;
        this.httpClientFactory = new PinnedHttpClientFactory();
    }

    public HealthCheckOutcome check(
            URI targetUri,
            String httpMethod
    ) {
        if (targetUri == null) {
            throw new IllegalArgumentException(
                    "Target URI cannot be null."
            );
        }

        if (httpMethod == null) {
            throw new IllegalArgumentException(
                    "HTTP method cannot be null."
            );
        }

        String normalizedMethod =
                httpMethod.trim().toUpperCase(Locale.ROOT);

        if (!normalizedMethod.equals("GET")
                && !normalizedMethod.equals("HEAD")) {
            throw new IllegalArgumentException(
                    "Only GET and HEAD monitoring requests are allowed."
            );
        }

        // Revalidate the URL and its destination before connecting.
        URI validatedUri =
                targetUrlValidator.validateUrl(targetUri.toString());

        List<InetAddress> validatedAddresses =
                targetUrlValidator.validateDestination(validatedUri);

        ClassicHttpRequest request =
                normalizedMethod.equals("GET")
                        ? new HttpGet(validatedUri)
                        : new HttpHead(validatedUri);

        request.setHeader("Accept", "*/*");
        request.setHeader("User-Agent", "API-Sentinel-Monitor/1.0");

        long startTime = System.nanoTime();

        try (CloseableHttpClient client =
                     httpClientFactory.createClient(
                             validatedUri.getHost(),
                             validatedAddresses
                     )) {

            int statusCode = client.execute(
                    request,
                    response -> {
                        HttpEntity entity = response.getEntity();

                        if (entity != null) {
                            EntityUtils.consume(entity);
                        }

                        return response.getCode();
                    }
            );

            long responseTimeMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            MonitoringStatus status =
                    statusCode >= 200 && statusCode < 300
                            ? MonitoringStatus.SUCCESS
                            : MonitoringStatus.HTTP_ERROR;

            return new HealthCheckOutcome(
                    status,
                    statusCode,
                    responseTimeMs,
                    status == MonitoringStatus.SUCCESS
                            ? null
                            : "Endpoint returned HTTP status " + statusCode
            );

        } catch (InterruptedIOException exception) {

            long responseTimeMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            return new HealthCheckOutcome(
                    MonitoringStatus.TIMEOUT,
                    null,
                    responseTimeMs,
                    "Monitoring request timed out."
            );

        } catch (IOException exception) {

            long responseTimeMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            return new HealthCheckOutcome(
                    MonitoringStatus.CONNECTION_ERROR,
                    null,
                    responseTimeMs,
                    "Unable to connect to the endpoint."
            );
        }
    }

    public record HealthCheckOutcome(
            MonitoringStatus status,
            Integer httpStatusCode,
            Long responseTimeMs,
            String errorMessage
    ) {
    }
}
