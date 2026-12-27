
package com.capstone.api_sentinel.discovery.security;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

public final class IpAddressPolicy {

    private IpAddressPolicy() {
        // Utility class
    }

    /*
     * IPv4 ranges that must not be accessed by automatic discovery.
     *
     * This is a conservative deny list based on IANA special-purpose
     * address allocations.
     */
    private static final List<String> IPV4_BLOCKED_RANGES = List.of(
            "0.0.0.0/8",
            "10.0.0.0/8",
            "100.64.0.0/10",
            "127.0.0.0/8",
            "169.254.0.0/16",
            "172.16.0.0/12",
            "192.0.0.0/24",
            "192.0.2.0/24",
            "192.88.99.0/24",
            "192.168.0.0/16",
            "198.18.0.0/15",
            "198.51.100.0/24",
            "203.0.113.0/24",
            "224.0.0.0/4",
            "240.0.0.0/4"
    );

    /*
     * IPv6 policy:
     * Only consider the global-unicast allocation 2000::/3.
     * Then reject special-purpose ranges within it.
     */
    private static final String IPV6_GLOBAL_UNICAST = "2000::/3";

    private static final List<String> IPV6_BLOCKED_RANGES = List.of(
            "2001::/23",
            "2001:2::/48",
            "2001:db8::/32",
            "2002::/16",
            "3fff::/20",
            "5f00::/16"
    );

    public static boolean isPublicAddress(InetAddress address) {

        if (address == null) {
            return false;
        }

        byte[] bytes = address.getAddress();

        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }

        // IPv4
        if (bytes.length == 4) {
            return isIpv4Public(bytes);
        }

        // IPv6
        if (bytes.length == 16) {
            return isIpv6Public(bytes);
        }

        return false;
    }

    private static boolean isIpv4Public(byte[] address) {

        for (String range : IPV4_BLOCKED_RANGES) {

            if (isInCidr(address, range)) {
                return false;
            }
        }

        return true;
    }

    private static boolean isIpv6Public(byte[] address) {

        // Reject IPv4-mapped IPv6 addresses.
        // They must not bypass IPv4 validation.
        if (isInCidr(address, "::ffff:0:0/96")) {
            return false;
        }

        // Accept only IPv6 global-unicast allocation.
        if (!isInCidr(address, IPV6_GLOBAL_UNICAST)) {
            return false;
        }

        for (String range : IPV6_BLOCKED_RANGES) {

            if (isInCidr(address, range)) {
                return false;
            }
        }

        return true;
    }

    private static boolean isInCidr(
            byte[] address,
            String cidr) {

        String[] parts = cidr.split("/");

        try {
            byte[] networkAddress =
                    InetAddress.getByName(parts[0]).getAddress();

            if (address.length != networkAddress.length) {
                return false;
            }

            int prefixLength = Integer.parseInt(parts[1]);

            int maxPrefixLength = address.length * 8;

            if (prefixLength < 0 ||
                    prefixLength > maxPrefixLength) {
                throw new IllegalArgumentException(
                        "Invalid CIDR prefix: " + cidr
                );
            }

            int fullBytes = prefixLength / 8;
            int remainingBits = prefixLength % 8;

            for (int i = 0; i < fullBytes; i++) {

                if (address[i] != networkAddress[i]) {
                    return false;
                }
            }

            if (remainingBits > 0) {

                int mask = (0xFF << (8 - remainingBits)) & 0xFF;

                int addressByte =
                        Byte.toUnsignedInt(address[fullBytes]);

                int networkByte =
                        Byte.toUnsignedInt(networkAddress[fullBytes]);

                if ((addressByte & mask) != (networkByte & mask)) {
                    return false;
                }
            }

            return true;

        } catch (UnknownHostException exception) {

            throw new IllegalStateException(
                    "Invalid IP range configuration: " + cidr,
                    exception
            );
        }
    }
}
