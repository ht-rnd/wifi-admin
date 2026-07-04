package hr.telekom.wifi_admin.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wifi.platform")
public record WifiPlatformProperties(
        String url,
        Duration connectTimeout,
        Duration readTimeout
) {
}
