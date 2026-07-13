package hr.telekom.wifi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configuration for the nightly platform→database synchronization job.
 */
@ConfigurationProperties(prefix = "wifi.sync")
public record SyncProperties(
        /** Master switch for the scheduled job. */
        boolean enabled,
        /** Cron expression controlling when the job runs. */
        String cron,
        /** Maximum number of CPEs to synchronize in a single run. */
        int batchSize,
        /** Explicit CPE ids to synchronize (the platform exposes no listing operation). */
        List<String> cpeIds
) {
    public SyncProperties {
        if (batchSize <= 0) {
            batchSize = 50;
        }
        if (cpeIds == null) {
            cpeIds = List.of();
        }
    }
}
