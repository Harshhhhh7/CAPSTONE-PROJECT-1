
package com.capstone.api_sentinel.discovery.network;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

@Component
public class TargetDnsResolver {

    public InetAddress[] resolve(String hostname) {

        if (hostname == null || hostname.isBlank()) {
            throw new IllegalArgumentException(
                    "Hostname must not be empty"
            );
        }

        try {
            return InetAddress.getAllByName(hostname);

        } catch (UnknownHostException exception) {
            throw new IllegalArgumentException(
                    "Unable to resolve target hostname"
            );
        }
    }
}
