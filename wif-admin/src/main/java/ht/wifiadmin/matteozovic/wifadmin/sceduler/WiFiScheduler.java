package ht.wifiadmin.matteozovic.wifadmin.sceduler;

import ht.wifiadmin.matteozovic.wifadmin.config.WiFiSyncProperties;
import ht.wifiadmin.matteozovic.wifadmin.controller.WiFiAdminRestController;
import ht.wifiadmin.matteozovic.wifadmin.service.WiFiConfigurationService;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.text.MessageFormat;

@Component
public class WiFiScheduler {
    private static final Logger log = LoggerFactory.getLogger(WiFiScheduler.class);
    private final WiFiSyncProperties wiFiSyncProperties;
    private final WiFiConfigurationService service;

    public WiFiScheduler(WiFiSyncProperties wiFiSyncProperties, WiFiConfigurationService service) {
        this.wiFiSyncProperties = wiFiSyncProperties;
        this.service = service;
    }

    @Scheduled(cron = "${wifi.sync.cron}")
    public void syncWiFiConfiguration() {
        if (!wiFiSyncProperties.enabled()) {

            log.info("Synchronization is disabled");
            return;
        }
        if (wiFiSyncProperties.cpeIds() == null || wiFiSyncProperties.cpeIds().isEmpty()) {
            log.info("Synchronization skipped: Reason no CPE ID-s configured for synchronisation");
            return;
        }
        Integer limit=Math.min(wiFiSyncProperties.maxCPE(),wiFiSyncProperties.cpeIds().size());
        log.info(MessageFormat.format("Synchronization for {0} CPE records",limit));

        wiFiSyncProperties.cpeIds().stream().limit(limit).forEach(s -> syncCPE(s));
    }
    private void syncCPE(String cpeId){
        try {


            WiFiConfigurationResponse response = service.getConfigurationFromPlatform(cpeId);
            log.info(MessageFormat.format("Synchronization WiFi configuration for cpeId: {0} whit parameters: " +
                    "WiFi Band: {1} " +
                    "ssid: {2} " +
                    "Encryption Type: {3} ", response.cpeId(), response.wifiBand(), response.ssid(), response.encryptionType()));
        }catch (Exception exception){
            log.warn(MessageFormat.format("Failed to syncronize WiFi configuration for cpeId: {0} whit error message: {1}",cpeId,exception.getMessage()));
        }
    }
}
