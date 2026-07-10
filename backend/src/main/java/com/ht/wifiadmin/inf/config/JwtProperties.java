package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT configuration bound from {@code app.jwt.*}.
 *
 * @param secret            HS256 signing secret (≥ 32 bytes). Dev-only default; override via {@code JWT_SECRET}
 *                          in any non-local profile.
 * @param expirationMinutes token lifetime in minutes; defaults to 15.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Integer expirationMinutes) {

    public JwtProperties {
        expirationMinutes = (expirationMinutes == null) ? 15 : expirationMinutes;
    }
}
