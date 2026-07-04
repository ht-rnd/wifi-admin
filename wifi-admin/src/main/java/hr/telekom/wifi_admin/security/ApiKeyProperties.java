package hr.telekom.wifi_admin.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wifi.security")
public record ApiKeyProperties(
        String headerName,
        String apiKey
) {
}
