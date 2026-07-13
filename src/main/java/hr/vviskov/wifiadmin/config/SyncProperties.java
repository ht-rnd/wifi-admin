package hr.vviskov.wifiadmin.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "wifi.sync")
public record SyncProperties(
        @Min(1) int batchSize
) {}
