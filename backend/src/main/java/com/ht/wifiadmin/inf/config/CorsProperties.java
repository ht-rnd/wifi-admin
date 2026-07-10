package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * CORS configuration bound from {@code app.cors.*}. The browser frontend runs on a different origin/port
 * (e.g. {@code http://localhost:8082}) than the API ({@code :8081}), so its origin must be allowlisted.
 *
 * @param allowedOrigins the browser origins allowed to call the API; defaults to {@code http://localhost:8082}
 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = (allowedOrigins == null || allowedOrigins.isEmpty())
                ? List.of("http://localhost:8082")
                : List.copyOf(allowedOrigins);
    }
}
