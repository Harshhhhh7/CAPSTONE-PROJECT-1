
package com.capstone.api_sentinel.discovery.network;

import org.apache.hc.client5.http.DnsResolver;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;

public class PinnedDnsResolver implements DnsResolver {

    private final String expectedHostname;
    private final InetAddress[] validatedAddresses;

    public PinnedDnsResolver(
            String expectedHostname,
            List<InetAddress> validatedAddresses) {

        if (expectedHostname == null || expectedHostname.isBlank()) {
            throw new IllegalArgumentException(
                    "Expected hostname must not be empty"
            );
        }

        if (validatedAddresses == null || validatedAddresses.isEmpty()) {
            throw new IllegalArgumentException(
                    "Validated IP addresses must not be empty"
            );
        }

        this.expectedHostname =
                expectedHostname.toLowerCase(Locale.ROOT);

        this.validatedAddresses =
                validatedAddresses.toArray(new InetAddress[0]);
    }

    @Override
    public InetAddress[] resolve(String hostname)
            throws UnknownHostException {

        validateHostname(hostname);

        return validatedAddresses.clone();
    }

    @Override
    public String resolveCanonicalHostname(String hostname)
            throws UnknownHostException {

        validateHostname(hostname);

        // Preserve the original hostname.
        // Do not perform another DNS lookup.
        return expectedHostname;
    }

    private void validateHostname(String hostname)
            throws UnknownHostException {

        if (hostname == null ||
                !expectedHostname.equals(
                        hostname.toLowerCase(Locale.ROOT))) {

            throw new UnknownHostException(
                    "Hostname is not approved for this connection"
            );
        }
    }
}
