package hr.vviskov.wifiadmin.scheduler;

import hr.vviskov.wifiadmin.config.SyncProperties;
import hr.vviskov.wifiadmin.db.WifiConfigurationRepository;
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

    private final WifiConfigurationRepository repository;
    private final WifiPlatformAdapter platform;
    private final SyncProperties syncProperties;

    @Scheduled(cron = "${wifi.sync.cron}")
    public void sync() {
        List<String> cpeIds = repository.findCpeIds(syncProperties.batchSize());
        log.info("Starting nightly sync for {} CPE(s)", cpeIds.size());
        int success = 0;
        int failed = 0;
        for (String cpeId : cpeIds) {
            try {
                repository.saveDomain(platform.getConfiguration(cpeId));
                success++;
            } catch (Exception e) {
                log.warn("Sync failed for cpeId={}: {}", cpeId, e.getMessage());
                failed++;
            }
        }
        log.info("Nightly sync complete: success={}, failed={}", success, failed);
    }
}
