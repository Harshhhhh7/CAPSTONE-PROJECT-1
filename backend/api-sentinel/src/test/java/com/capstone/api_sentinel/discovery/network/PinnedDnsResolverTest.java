
package com.capstone.api_sentinel.discovery.network;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PinnedDnsResolverTest {

    private PinnedDnsResolver resolver;

    private InetAddress approvedAddress;

    @BeforeEach
    void setUp() throws UnknownHostException {

        approvedAddress = InetAddress.getByAddress(
                new byte[]{8, 8, 8, 8}
        );

        resolver = new PinnedDnsResolver(
                "api.example.com",
                List.of(approvedAddress)
        );
    }

    @Test
    void shouldReturnApprovedIpAddress()
            throws UnknownHostException {

        InetAddress[] result =
                resolver.resolve("api.example.com");

        assertEquals(1, result.length);
        assertEquals(approvedAddress, result[0]);
    }

    @Test
    void shouldAcceptHostnameIgnoringCase()
            throws UnknownHostException {

        InetAddress[] result =
                resolver.resolve("API.EXAMPLE.COM");

        assertEquals(1, result.length);
        assertEquals(approvedAddress, result[0]);
    }

    @Test
    void shouldRejectUnapprovedHostname() {

        assertThrows(
                UnknownHostException.class,
                () -> resolver.resolve("localhost")
        );
    }

    @Test
    void shouldRejectEmptyAddressList() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PinnedDnsResolver(
                        "api.example.com",
                        List.of()
                )
        );
    }

    @Test
    void shouldReturnDefensiveCopy()
            throws UnknownHostException {

        InetAddress[] first =
                resolver.resolve("api.example.com");

        first[0] = InetAddress.getLoopbackAddress();

        InetAddress[] second =
                resolver.resolve("api.example.com");

        assertEquals(approvedAddress, second[0]);
    }
}
