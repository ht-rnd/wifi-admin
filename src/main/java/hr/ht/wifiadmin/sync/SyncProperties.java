package hr.ht.wifiadmin.sync;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Postavke noćne sinkronizacije (prefiks {@code wifi.sync.*} u application.yml).
 *
 * @param enabled   uključuje/isključuje scheduler
 * @param cron      kada se pokreće (Spring cron: sekunda minuta sat dan mjesec dan-u-tjednu)
 * @param zone      vremenska zona za cron
 * @param batchSize koliko CPE-ova se najviše osvježi po pokretanju
 */
@Validated
@ConfigurationProperties(prefix = "wifi.sync")
public record SyncProperties(
        boolean enabled,
        @NotBlank String cron,
        @NotBlank String zone,
        @Min(1) int batchSize) {
}
