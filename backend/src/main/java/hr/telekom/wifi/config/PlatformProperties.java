package hr.telekom.wifi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuration for the downstream WiFi platform SOAP endpoint.
 */
@ConfigurationProperties(prefix = "platform.soap")
public record PlatformProperties(
        /** Absolute URL of the SOAP endpoint, e.g. http://localhost:8080/platform. */
        String url,
        /** Connect timeout when opening the socket to the platform. */
        Duration connectTimeout,
        /** Read timeout while waiting for the platform response. */
        Duration readTimeout
) {
    public PlatformProperties {
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(3);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(5);
        }
    }
}
