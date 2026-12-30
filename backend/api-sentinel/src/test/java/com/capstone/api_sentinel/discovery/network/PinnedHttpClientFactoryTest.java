
package com.capstone.api_sentinel.discovery.network;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PinnedHttpClientFactoryTest {

    @Test
    void shouldCreateHttpClientWithPinnedDns() throws Exception {

        InetAddress approvedAddress =
                InetAddress.getByAddress(
                        new byte[]{8, 8, 8, 8}
                );

        PinnedHttpClientFactory factory =
                new PinnedHttpClientFactory();

        try (CloseableHttpClient client =
                     factory.createClient(
                             "api.example.com",
                             List.of(approvedAddress)
                     )) {

            assertNotNull(client);
        }
    }

    @Test
    void shouldRejectEmptyAddressList() {

        PinnedHttpClientFactory factory =
                new PinnedHttpClientFactory();

        assertThrows(
                IllegalArgumentException.class,
                () -> factory.createClient(
                        "api.example.com",
                        List.of()
                )
        );
    }
}
