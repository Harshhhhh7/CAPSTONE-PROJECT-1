
package com.capstone.api_sentinel.discovery.network;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;

import java.net.InetAddress;
import java.util.List;

public class PinnedHttpClientFactory {

    public PoolingHttpClientConnectionManager create(
            String hostname,
            List<InetAddress> validatedAddresses) {

        PinnedDnsResolver dnsResolver =
                new PinnedDnsResolver(hostname, validatedAddresses);

        ConnectionConfig connectionConfig =
                ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.ofSeconds(5))
                        .setSocketTimeout(Timeout.ofSeconds(10))
                        .setTimeToLive(TimeValue.ofMinutes(1))
                        .build();

        return PoolingHttpClientConnectionManagerBuilder.create()
                .setDnsResolver(dnsResolver)
                .setDefaultConnectionConfig(connectionConfig)
                .setMaxConnTotal(5)
                .setMaxConnPerRoute(2)
                .build();
    }

    public CloseableHttpClient createClient(
            String hostname,
            List<InetAddress> validatedAddresses) {

        PoolingHttpClientConnectionManager connectionManager =
                create(hostname, validatedAddresses);

        RequestConfig requestConfig =
                RequestConfig.custom()
                        .setResponseTimeout(Timeout.ofSeconds(10))
                        .build();

        return HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .disableRedirectHandling()
                .build();
    }
}
