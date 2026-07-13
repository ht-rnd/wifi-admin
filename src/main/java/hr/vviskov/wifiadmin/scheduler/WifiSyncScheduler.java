package hr.vviskov.wifiadmin.scheduler;

import hr.vviskov.wifiadmin.config.SyncProperties;
import hr.vviskov.wifiadmin.db.WifiConfigurationStore;
import hr.vviskov.wifiadmin.platform.WifiPlatformAdapter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WifiSyncScheduler {

    private final WifiConfigurationStore store;
    private final WifiPlatformAdapter platform;
    private final SyncProperties syncProperties;

    @Scheduled(cron = "${wifi.sync.cron}")
    public void sync() {
        List<String> cpeIds = store.findCpeIds(syncProperties.batchSize());
        log.info("Starting nightly sync for {} CPE(s)", cpeIds.size());
        int success = 0;
        int failed = 0;
        for (String cpeId : cpeIds) {
            try {
                store.save(platform.getConfiguration(cpeId));
                success++;
            } catch (Exception e) {
                log.warn("Sync failed for cpeId={}", cpeId, e);
                failed++;
            }
        }
        log.info("Nightly sync complete: success={}, failed={}", success, failed);
    }
}
