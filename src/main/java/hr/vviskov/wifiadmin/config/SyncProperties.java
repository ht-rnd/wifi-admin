package hr.vviskov.wifiadmin.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "wifi.sync")
public record SyncProperties(
        @NotBlank String cron,
        @Min(1) int batchSize
) {}
