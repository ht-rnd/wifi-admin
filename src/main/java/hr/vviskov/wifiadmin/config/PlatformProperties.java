package hr.vviskov.wifiadmin.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "wifi.platform")
public record PlatformProperties(
        @NotBlank @URL String url,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        boolean logEnvelopes
) {}
