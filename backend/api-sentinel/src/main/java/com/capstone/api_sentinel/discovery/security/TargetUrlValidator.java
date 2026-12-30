
package com.capstone.api_sentinel.discovery.security;

import com.capstone.api_sentinel.discovery.network.TargetDnsResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class TargetUrlValidator {

    private static final Set<String> ALLOWED_SCHEMES =
            Set.of("http", "https");

    private static final String LOCAL_DEMO_HOST = "localhost";
    private static final int LOCAL_DEMO_PORT = 8081;

    private final TargetDnsResolver dnsResolver;
    private final boolean localDemoEnabled;

    public TargetUrlValidator(
            TargetDnsResolver dnsResolver,
            @Value("${app.discovery.local-demo.enabled:false}")
            boolean localDemoEnabled) {

        this.dnsResolver = dnsResolver;
        this.localDemoEnabled = localDemoEnabled;
    }

    public URI validateUrl(String url) {

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException(
                    "Target URL must not be empty"
            );
        }

        final URI uri;

        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(
                    "Target URL has an invalid format"
            );
        }

        String scheme = uri.getScheme();

        if (scheme == null ||
                !ALLOWED_SCHEMES.contains(
                        scheme.toLowerCase(Locale.ROOT))) {

            throw new IllegalArgumentException(
                    "Only HTTP and HTTPS URLs are allowed"
            );
        }

        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException(
                    "Target URL must contain a valid hostname"
            );
        }

        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException(
                    "Target URL must not contain embedded credentials"
            );
        }

        return uri;
    }

    public List<InetAddress> validateDestination(URI uri) {

        if (uri == null || uri.getHost() == null) {
            throw new IllegalArgumentException(
                    "A valid target URI is required"
            );
        }

        InetAddress[] addresses =
                dnsResolver.resolve(uri.getHost());

        if (addresses.length == 0) {
            throw new IllegalArgumentException(
                    "Target hostname did not resolve"
            );
        }

        // Explicit local-demo exception.
        if (isLocalDemoTarget(uri)) {

            List<InetAddress> loopbackAddresses =
                    new ArrayList<>();

            for (InetAddress address : addresses) {

                if (!address.isLoopbackAddress()) {
                    throw new IllegalArgumentException(
                            "Local demo hostname resolved to a non-loopback address"
                    );
                }

                loopbackAddresses.add(address);
            }

            return List.copyOf(loopbackAddresses);
        }

        // Normal security policy remains unchanged.
        List<InetAddress> validatedAddresses =
                new ArrayList<>();

        for (InetAddress address : addresses) {

            if (!IpAddressPolicy.isPublicAddress(address)) {
                throw new IllegalArgumentException(
                        "Target resolves to a private or reserved IP address"
                );
            }

            validatedAddresses.add(address);
        }

        return List.copyOf(validatedAddresses);
    }


    private boolean isLocalDemoTarget(URI uri) {

        String path = uri.getPath();

        return localDemoEnabled
                && "http".equalsIgnoreCase(uri.getScheme())
                && LOCAL_DEMO_HOST.equalsIgnoreCase(uri.getHost())
                && uri.getPort() == LOCAL_DEMO_PORT
                && (path == null
                || path.isEmpty()
                || "/".equals(path)
                || "/v3/api-docs".equals(path)
                || path.startsWith("/api/"))
                && uri.getQuery() == null
                && uri.getFragment() == null;
    }

}
