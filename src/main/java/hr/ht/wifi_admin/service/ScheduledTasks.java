package hr.ht.wifi_admin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {

    private final WifiConfigurationService wifiConfigurationService;

    @Scheduled(cron = "${wifi-admin.sync.cron}")
    public void syncWifiParameters() {
        log.info("Scheduler initiated for syncing WI-IF parameter data to DB");
        wifiConfigurationService.sync();
    }
}
