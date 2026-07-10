package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Read-cache freshness policy ({@code app.cache.*}).
 *
 * @param maxAge how long a stored CPE config is considered fresh; older rows are re-fetched from the
 *               platform on read. Defaults to 15 minutes.
 */
@ConfigurationProperties(prefix = "app.cache")
public record CacheProperties(Duration maxAge) {

    public CacheProperties {
        maxAge = maxAge == null ? Duration.ofMinutes(15) : maxAge;
    }
}
