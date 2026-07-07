package hr.telekom.wifi_admin.application.sync;

import hr.telekom.wifi_admin.config.WifiSyncProperties;
import hr.telekom.wifi_admin.domain.enums.SyncRunSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class WifiSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(WifiSyncScheduler.class);

    private final WifiSyncJobService syncJobService;
    private final WifiSyncProperties properties;

    public WifiSyncScheduler(WifiSyncJobService syncJobService, WifiSyncProperties properties) {
        this.syncJobService = syncJobService;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        if (properties.enabled() && properties.runOnStartup()) {
            log.info("Starting startup WiFi inventory sync");
            syncJobService.startAsync(SyncRunSource.STARTUP);
        }
    }

    @Scheduled(cron = "${wifi.sync.cron}")
    public void syncBySchedule() {
        if (properties.enabled()) {
            log.info("Starting scheduled WiFi inventory sync");
            syncJobService.startAsync(SyncRunSource.SCHEDULED);
        }
    }
}
