package hr.ht.wifiadmin.soap;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Postavke za spajanje na vanjsku SOAP platformu (prefiks {@code platform.*} u application.yml).
 */
@Validated
@ConfigurationProperties(prefix = "platform")
public record PlatformProperties(
        @NotBlank String url,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
