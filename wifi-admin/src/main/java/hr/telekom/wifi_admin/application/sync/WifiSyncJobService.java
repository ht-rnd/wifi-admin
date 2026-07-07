package hr.telekom.wifi_admin.application.sync;

import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
import hr.telekom.wifi_admin.application.port.SyncRunStore;
import hr.telekom.wifi_admin.config.WifiSyncProperties;
import hr.telekom.wifi_admin.domain.CpeInventoryItem;
import hr.telekom.wifi_admin.domain.SyncRun;
import hr.telekom.wifi_admin.domain.enums.SyncRunSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class WifiSyncJobService {
    private static final Logger log = LoggerFactory.getLogger(WifiSyncJobService.class);
    private final CpeInventoryStore inventoryStore;
    private final SyncRunStore syncRunStore;
    private final WifiSyncItemProcessor itemProcessor;
    private final WifiSyncProperties properties;
    private final Executor wifiSyncExecutor;
    private final Executor wifiSyncJobExecutor;

    public WifiSyncJobService(
            CpeInventoryStore inventoryStore,
            SyncRunStore syncRunStore,
            WifiSyncItemProcessor itemProcessor,
            WifiSyncProperties properties,
            @Qualifier("wifiSyncExecutor") Executor wifiSyncExecutor,
            @Qualifier("wifiSyncJobExecutor") Executor wifiSyncJobExecutor
    ) {
        this.inventoryStore = inventoryStore;
        this.syncRunStore = syncRunStore;
        this.itemProcessor = itemProcessor;
        this.properties = properties;
        this.wifiSyncExecutor = wifiSyncExecutor;
        this.wifiSyncJobExecutor = wifiSyncJobExecutor;
    }

    public SyncRun startAsync(SyncRunSource source) {
        SyncRun run = syncRunStore.start(source);
        CompletableFuture.runAsync(() -> runSync(run), wifiSyncJobExecutor);
        return run;
    }

    public SyncRun runSync(SyncRunSource source) {
        SyncRun run = syncRunStore.start(source);
        return runSync(run);
    }

    private SyncRun runSync(SyncRun run) {
        SyncRunCounters counters = new SyncRunCounters();
        int processed = 0;

        log.info("Starting WiFi sync job id={} source={}", run.id(), run.source());

        while (processed < properties.maxItemsPerRun()) {
            int remaining = properties.maxItemsPerRun() - processed;
            int batchSize = Math.min(properties.pageSize(), remaining);
            PageRequest pageRequest = PageRequest.of(
                    0,
                    batchSize,
                    Sort.by("syncPriority").ascending().and(Sort.by("cpeId").ascending())
            );
            Page<CpeInventoryItem> page = inventoryStore.findDue(Instant.now(), pageRequest);
            List<CpeInventoryItem> items = page.getContent();
            if (items.isEmpty()) {
                break;
            }
            List<CompletableFuture<CpeSyncResult>> futures = items.stream()
                    .limit(remaining)
                    .map(item -> CompletableFuture.supplyAsync(
                            () -> itemProcessor.syncOne(item.cpeId()),
                            wifiSyncExecutor
                    ))
                    .toList();

            for (CompletableFuture<CpeSyncResult> future : futures) {
                CpeSyncResult result = future.join();
                log.info(
                        "WiFi sync item runId={} cpeId={} status={} durationMs={} error={}",
                        run.id(),
                        result.cpeId(),
                        result.status(),
                        result.durationMs(),
                        result.errorMessage()
                );
                counters.addResult(result);
            }
            processed += futures.size();
        }

        SyncRun completed = syncRunStore.complete(
                run.id(),
                counters.total(),
                counters.success(),
                counters.notFound(),
                counters.failed()
        );
        log.info(
                "Completed WiFi sync job id={} total={} success={} notFound={} failed={}",
                completed.id(),
                completed.totalCount(),
                completed.successCount(),
                completed.notFoundCount(),
                completed.failedCount()
        );
        return completed;
    }
}
