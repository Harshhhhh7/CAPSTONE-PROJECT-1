
package com.capstone.api_sentinel.discovery.security;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IpAddressPolicyTest {

    private InetAddress address(String ip) throws Exception {
        return InetAddress.getByName(ip);
    }

    @Test
    void shouldAcceptPublicIpv4Address() throws Exception {

        assertTrue(
                IpAddressPolicy.isPublicAddress(
                        address("8.8.8.8")
                )
        );
    }

    @Test
    void shouldRejectPrivateIpv4Addresses() throws Exception {

        assertFalse(IpAddressPolicy.isPublicAddress(address("10.0.0.1")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("172.16.0.1")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("192.168.1.1")));
    }

    @Test
    void shouldRejectLoopbackIpv4Address() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("127.0.0.1")
                )
        );
    }

    @Test
    void shouldRejectLinkLocalIpv4Address() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("169.254.10.20")
                )
        );
    }

    @Test
    void shouldRejectSharedAddressSpace() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("100.64.0.1")
                )
        );
    }

    @Test
    void shouldRejectDocumentationIpv4Ranges() throws Exception {

        assertFalse(IpAddressPolicy.isPublicAddress(address("192.0.2.1")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("198.51.100.1")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("203.0.113.1")));
    }

    @Test
    void shouldRejectBenchmarkingIpv4Range() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("198.18.0.1")
                )
        );
    }

    @Test
    void shouldRejectMulticastAndReservedIpv4Ranges() throws Exception {

        assertFalse(IpAddressPolicy.isPublicAddress(address("224.0.0.1")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("240.0.0.1")));
    }

    @Test
    void shouldAcceptPublicIpv6Address() throws Exception {

        assertTrue(
                IpAddressPolicy.isPublicAddress(
                        address("2606:4700:4700::1111")
                )
        );
    }

    @Test
    void shouldRejectIpv6LoopbackAddress() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("::1")
                )
        );
    }

    @Test
    void shouldRejectIpv6UniqueLocalAddress() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("fc00::1")
                )
        );
    }

    @Test
    void shouldRejectIpv6LinkLocalAddress() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("fe80::1")
                )
        );
    }

    @Test
    void shouldRejectIpv6DocumentationRange() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("3fff::1")
                )
        );
    }

    @Test
    void shouldRejectIpv6MappedIpv4Address() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("::ffff:192.168.1.1")
                )
        );
    }

    @Test
    void shouldRejectIpv6TransitionAndSpecialRanges() throws Exception {

        assertFalse(IpAddressPolicy.isPublicAddress(address("2002::1")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("5f00::1")));
    }

    @Test
    void shouldRejectNullAddress() {

        assertFalse(
                IpAddressPolicy.isPublicAddress(null)
        );
    }
    @Test
    void shouldRejectIpv6BenchmarkingRange() throws Exception {

        assertFalse(
                IpAddressPolicy.isPublicAddress(
                        address("2001:2::1")
                )
        );
    }
    @Test
    void shouldRejectIpv4AddressesAtCidrBoundaries() throws Exception {

        // First and last addresses inside 172.16.0.0/12
        assertFalse(IpAddressPolicy.isPublicAddress(address("172.16.0.0")));
        assertFalse(IpAddressPolicy.isPublicAddress(address("172.31.255.255")));

        // Addresses immediately outside the blocked range
        assertTrue(IpAddressPolicy.isPublicAddress(address("172.15.255.255")));
        assertTrue(IpAddressPolicy.isPublicAddress(address("172.32.0.0")));
    }
}
