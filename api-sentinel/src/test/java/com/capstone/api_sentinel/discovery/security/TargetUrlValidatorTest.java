
package com.capstone.api_sentinel.discovery.security;

import com.capstone.api_sentinel.discovery.network.TargetDnsResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

class TargetUrlValidatorTest {

    private TargetUrlValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TargetUrlValidator(
                new TargetDnsResolver(),
                false
        );
    }

    // Basic URL validation tests

    @Test
    void shouldAcceptValidHttpsUrl() {

        URI result = validator.validateUrl(
                "https://api.example.com"
        );

        assertEquals("https", result.getScheme());
        assertEquals("api.example.com", result.getHost());
    }

    @Test
    void shouldAcceptValidHttpUrl() {

        URI result = validator.validateUrl(
                "http://localhost:8080"
        );

        assertEquals("http", result.getScheme());
        assertEquals("localhost", result.getHost());
        assertEquals(8080, result.getPort());
    }

    @Test
    void shouldRejectEmptyUrl() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateUrl("")
        );
    }

    @Test
    void shouldRejectUnsupportedScheme() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateUrl("ftp://example.com")
        );
    }

    @Test
    void shouldRejectUrlWithoutHostname() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateUrl("https:///api/products")
        );
    }

    @Test
    void shouldRejectEmbeddedCredentials() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateUrl(
                        "https://admin:password@example.com"
                )
        );
    }

    // IPv4 destination validation tests

    @Test
    void shouldRejectLoopbackAddress() {

        URI uri = validator.validateUrl("http://127.0.0.1:8080");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectPrivateNetworkAddress() {

        URI uri = validator.validateUrl("http://192.168.1.10");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectLinkLocalAddress() {

        URI uri = validator.validateUrl("http://169.254.169.254");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldAcceptPublicIpAddress() {

        URI uri = validator.validateUrl("http://8.8.8.8");

        assertDoesNotThrow(
                () -> validator.validateDestination(uri)
        );
    }

    // Additional IPv4 special-purpose range tests

    @Test
    void shouldRejectSharedAddressSpace() {

        URI uri = validator.validateUrl("http://100.64.0.1");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectDocumentationAddress() {

        URI uri = validator.validateUrl("http://192.0.2.1");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectBenchmarkingAddress() {

        URI uri = validator.validateUrl("http://198.18.0.1");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    // IPv6 destination validation tests

    @Test
    void shouldRejectIpv6LoopbackAddress() {

        URI uri = validator.validateUrl("http://[::1]:8080");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectIpv6UniqueLocalAddress() {

        URI uri = validator.validateUrl("http://[fc00::1]");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectIpv6DocumentationAddress() {

        URI uri = validator.validateUrl("http://[2001:db8::1]");

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldAcceptPublicIpv6Address() {

        URI uri = validator.validateUrl(
                "http://[2606:4700:4700::1111]"
        );

        assertDoesNotThrow(
                () -> validator.validateDestination(uri)
        );
    }
    @Test
    void shouldRejectLocalhostWhenLocalDemoIsDisabled() {

        URI uri = validator.validateUrl(
                "http://localhost:8081"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectPrivateAddressWhenLocalDemoIsEnabled() {

        TargetUrlValidator demoValidator =
                new TargetUrlValidator(
                        new TargetDnsResolver(),
                        true
                );

        URI uri = demoValidator.validateUrl(
                "http://192.168.1.10:8081"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> demoValidator.validateDestination(uri)
        );
    }

    @Test
    void shouldRejectLocalhostOnDifferentPortWhenLocalDemoIsEnabled() {

        TargetUrlValidator demoValidator =
                new TargetUrlValidator(
                        new TargetDnsResolver(),
                        true
                );

        URI uri = demoValidator.validateUrl(
                "http://localhost:8080"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> demoValidator.validateDestination(uri)
        );
    }

    @Test
    void shouldAcceptLocalDemoWhenEnabled() {

        TargetUrlValidator demoValidator =
                new TargetUrlValidator(
                        new TargetDnsResolver(),
                        true
                );

        URI uri = demoValidator.validateUrl(
                "http://localhost:8081"
        );

        assertDoesNotThrow(
                () -> demoValidator.validateDestination(uri)
        );
    }
}
