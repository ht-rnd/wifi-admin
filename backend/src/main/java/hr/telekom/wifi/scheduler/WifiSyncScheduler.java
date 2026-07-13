package hr.telekom.wifi.scheduler;

import hr.telekom.wifi.config.SyncProperties;
import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.persistence.WifiConfigurationStore;
import hr.telekom.wifi.soap.CpeNotFoundException;
import hr.telekom.wifi.soap.PlatformCommunicationException;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Periodically refreshes the local database from the platform. Enabled by
 * {@code wifi.sync.enabled=true}; the schedule and CPE set are configurable via
 * {@link SyncProperties}.
 */
@Component
@ConditionalOnProperty(name = "wifi.sync.enabled", havingValue = "true")
@EnableConfigurationProperties(SyncProperties.class)
public class WifiSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(WifiSyncScheduler.class);

    private final SyncProperties properties;
    private final WifiPlatformClient platformClient;
    private final WifiConfigurationStore store;

    public WifiSyncScheduler(SyncProperties properties, WifiPlatformClient platformClient, WifiConfigurationStore store) {
        this.properties = properties;
        this.platformClient = platformClient;
        this.store = store;
    }

    @Scheduled(cron = "${wifi.sync.cron}")
    public void sync() {
        List<String> targets = properties.cpeIds().stream().limit(properties.batchSize()).toList();
        if (targets.isEmpty()) {
            log.info("WiFi sync skipped: no cpe-ids configured");
            return;
        }
        log.info("Starting WiFi sync for {} CPE(s)", targets.size());
        int synced = 0;
        int failed = 0;
        for (String cpeId : targets) {
            try {
                WifiConfiguration config = platformClient.getConfiguration(cpeId);
                store.save(config);
                synced++;
            } catch (CpeNotFoundException e) {
                log.warn("Sync: CPE {} not found on platform, skipping", cpeId);
                failed++;
            } catch (PlatformCommunicationException e) {
                log.warn("Sync: platform error for CPE {}: {}", cpeId, e.getMessage());
                failed++;
            }
        }
        log.info("WiFi sync finished: {} synced, {} failed", synced, failed);
    }
}
