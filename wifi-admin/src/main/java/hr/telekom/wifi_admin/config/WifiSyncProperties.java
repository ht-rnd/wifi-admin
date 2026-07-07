package hr.telekom.wifi_admin.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wifi.sync")
public record WifiSyncProperties(
        boolean enabled,
        boolean runOnStartup,
        String cron,
        int pageSize,
        int concurrency,
        int maxItemsPerRun,
        Duration freshnessTtl,
        Duration lockTimeout
) {
    public WifiSyncProperties {
        if (freshnessTtl == null) {
            freshnessTtl = Duration.ofHours(24);
        }
        if (lockTimeout == null) {
            lockTimeout = Duration.ofMinutes(30);
        }
    }
}
