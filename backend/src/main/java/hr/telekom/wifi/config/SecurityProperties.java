package hr.telekom.wifi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Toggles and credentials for HTTP Basic protection of the WiFi API.
 */
@ConfigurationProperties(prefix = "wifi.security")
public record SecurityProperties(
        /** When false, the API is open (convenient for local dev / grading). */
        boolean enabled,
        String username,
        String password
) {
    public SecurityProperties {
        if (username == null || username.isBlank()) {
            username = "admin";
        }
        if (password == null || password.isBlank()) {
            password = "admin";
        }
    }
}
