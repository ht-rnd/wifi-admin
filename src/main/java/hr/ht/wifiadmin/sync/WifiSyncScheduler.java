package hr.ht.wifiadmin.sync;

import hr.ht.wifiadmin.logging.LogContext;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Pokreće sinkronizaciju prema {@code wifi.sync.cron} (default: svaku noć u 2:00).
 * Isključuje se s {@code wifi.sync.enabled=false}.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "wifi.sync.enabled", havingValue = "true")
public class WifiSyncScheduler {

    private final WifiSyncService syncService;
    private final SyncProperties properties;

    public WifiSyncScheduler(WifiSyncService syncService, SyncProperties properties) {
        this.syncService = syncService;
        this.properties = properties;
    }

    @Scheduled(cron = "${wifi.sync.cron}", zone = "${wifi.sync.zone}")
    public void syncNightly() {
        MDC.put(LogContext.REQUEST_ID, "sync");
        try {
            syncService.syncLeastRecentlySynced(properties.batchSize());
        } finally {
            MDC.remove(LogContext.REQUEST_ID);
        }
    }
}
