package com.ht.wifiadmin.inf.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration for the upstream WiFi platform SOAP endpoint.
 *
 * <p>Bound from {@code platform.soap.*}. The endpoint can be overridden per environment,
 * e.g. {@code PLATFORM_SOAP_ENDPOINT=http://platform-mock:3000/platform} inside Docker.</p>
 */
@Validated
@ConfigurationProperties(prefix = "platform.soap")
public record SoapProperties(

        @NotBlank
        String endpoint,

        @NotNull
        Duration connectTimeout,

        @NotNull
        Duration readTimeout
) {
}
