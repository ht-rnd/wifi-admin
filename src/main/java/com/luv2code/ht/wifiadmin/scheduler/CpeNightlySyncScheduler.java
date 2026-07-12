package com.luv2code.ht.wifiadmin.scheduler;

import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.rest.mapper.WifiConfigurationMapper;
import com.luv2code.ht.wifiadmin.service.WifiConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CpeNightlySyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(CpeNightlySyncScheduler.class);

    private final WifiConfigurationService wifiConfigurationService;
    private final WifiConfigurationMapper wifiConfigurationMapper;
    private final int batchSize;

    public CpeNightlySyncScheduler(
            WifiConfigurationService wifiConfigurationService,
            WifiConfigurationMapper wifiConfigurationMapper,
            @Value("${wifi-admin.sync.batch-size:50}") int batchSize
    ) {
        this.wifiConfigurationService = wifiConfigurationService;
        this.wifiConfigurationMapper = wifiConfigurationMapper;
        this.batchSize = batchSize;
    }

    @Scheduled(cron = "${wifi-admin.sync.cron}")
    public void runNightlySync() {
        log.info("Starting nightly CPE sync with the external platform...");

        int pageNumber = 0;
        boolean hasMore = true;
        int totalSynced = 0;

        while (hasMore) {
            Pageable pageable = PageRequest.of(pageNumber, batchSize);
            List<WifiConfiguration> batch = wifiConfigurationService.getWifiConfigurations(pageable)
                    .getContent();

            if (batch.isEmpty()) {
                break;
            }

            for (WifiConfiguration config : batch) {
                try {
                    WifiConfigurationDTO dto = wifiConfigurationMapper.toDTO(config);
                    wifiConfigurationService.updateWifiConfiguration(dto);
                    totalSynced++;
                } catch (Exception e) {
                    log.error("Failed to sync configuration for CPE ID: {} - Reason: {}",
                            config.getCpeId(), e.getMessage());
                }
            }

            log.info("Batch #{} processed. Iterated item count: {}", pageNumber + 1, batch.size());

            if (batch.size() < batchSize) {
                hasMore = false;
            } else {
                pageNumber++;
            }
        }

        log.info("Nightly CPE sync execution completed. Total successfully synchronized records: {}", totalSynced);
    }
}