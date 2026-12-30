
package com.capstone.api_sentinel.discovery.network;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.*;

class TargetDnsResolverTest {

    private TargetDnsResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new TargetDnsResolver();
    }

    @Test
    void shouldResolveLocalhost() {

        InetAddress[] addresses = resolver.resolve("localhost");

        assertNotNull(addresses);
        assertTrue(addresses.length > 0);
    }

    @Test
    void shouldRejectEmptyHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve("")
        );
    }

    @Test
    void shouldRejectInvalidHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(
                        "this-hostname-should-not-exist.invalid"
                )
        );
    }
}
