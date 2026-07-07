package hr.telekom.wifi_admin.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wifi.platform")
public record WifiPlatformProperties(
        String url,
        Duration connectTimeout,
        Duration readTimeout
) {
    public WifiPlatformProperties {
        if (url == null || url.isBlank()) {
            url = "http://localhost:8080/platform";
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(2);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(5);
        }
    }
}
