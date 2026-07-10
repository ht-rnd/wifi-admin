package com.ht.wifiadmin.service.impl;

import com.ht.wifiadmin.inf.config.SyncProperties;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.service.IWifiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Nightly job that refreshes the local store from the platform so reads stay served from the database.
 * Each CPE is refreshed independently — one failure (missing CPE, platform hiccup) is logged and the run
 * continues. The set of CPE ids comes from {@link SyncProperties} (the platform has no "list" operation).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformSyncService {

    private final IWifiService wifiService;
    private final SyncProperties properties;

    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        log.info("Platform sync requested on application startup");
        syncFromPlatform();
    }

    /**
     * Refreshes every configured CPE from the platform, one at a time. A failure on any single CPE is logged
     * and skipped so the remaining CPEs still sync; a summary (synced / skipped counts) is logged at the end.
     * Triggered automatically by the {@code app.sync.cron} schedule.
     */
    @Scheduled(cron = "${app.sync.cron}", zone = "${app.sync.zone}")
    public void syncFromPlatform() {
        List<String> cpeIds = cpeIds();
        int total = cpeIds.size();
        log.info("Platform sync starting for {} CPE(s): {}", total, cpeIds);

        int synced = 0;
        int skipped = 0;
        for (int i = 0; i < total; i++) {
            String cpeId = cpeIds.get(i);
            log.info("Platform sync [{}/{}]: refreshing cpeId={}", i + 1, total, cpeId);
            try {
                WifiConfigurationDto dto = wifiService.refreshFromPlatform(cpeId);
                synced++;
                log.info("Platform sync [{}/{}]: cpeId={} OK -> {}", i + 1, total, cpeId, dto);
            } catch (RuntimeException e) {
                skipped++;
                log.warn("Platform sync [{}/{}]: cpeId={} SKIPPED — {}", i + 1, total, cpeId, e.getMessage());
            }
        }
        log.info("Platform sync complete: total={}, synced={}, skipped={}", total, synced, skipped);
    }

    private List<String> cpeIds() {
        return IntStream.rangeClosed(1, properties.count())
                .mapToObj(i -> "%s%03d".formatted(properties.cpeIdPrefix(), i))
                .toList();
    }
}
