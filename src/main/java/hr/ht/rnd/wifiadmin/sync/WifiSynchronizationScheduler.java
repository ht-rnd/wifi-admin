package hr.ht.rnd.wifiadmin.sync;

import hr.ht.rnd.wifiadmin.service.WifiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class WifiSynchronizationScheduler {
    private static final Logger log = LoggerFactory.getLogger(WifiSynchronizationScheduler.class);
    private final WifiService wifiService;
    private final WifiSyncProperties properties;

    public WifiSynchronizationScheduler(WifiService wifiService, WifiSyncProperties properties) {
        this.wifiService = wifiService;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void synchronizeOnStartup() {
        if (properties.enabled() && properties.syncOnStartup()) {
            synchronize();
        }
    }

    @Scheduled(cron = "${wifi-sync.cron}", zone = "${wifi-sync.zone}")
    public void synchronizeAtNight() {
        if (properties.enabled()) {
            synchronize();
        }
    }

    public void synchronize() {
        var cpeIds = properties.cpeIds().stream().limit(properties.maxCpes()).toList();
        log.info("Starting WiFi synchronization for {} CPEs", cpeIds.size());
        int successful = 0;
        for (var cpeId : cpeIds) {
            try {
                wifiService.synchronize(cpeId);
                successful++;
            } catch (RuntimeException exception) {
                log.warn("Could not synchronize CPE {}: {}", cpeId, exception.getMessage());
            }
        }
        log.info("WiFi synchronization completed: {}/{} successful", successful, cpeIds.size());
    }
}
