package hr.telekom.wifi_admin.application.sync;

import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
import hr.telekom.wifi_admin.application.port.WifiConfigurationStore;
import hr.telekom.wifi_admin.config.WifiSyncProperties;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WifiSyncPersistenceService {

    private final WifiConfigurationStore configurationStore;
    private final CpeInventoryStore inventoryStore;
    private final WifiSyncProperties properties;

    public WifiSyncPersistenceService(
            WifiConfigurationStore configurationStore,
            CpeInventoryStore inventoryStore,
            WifiSyncProperties properties
    ) {
        this.configurationStore = configurationStore;
        this.inventoryStore = inventoryStore;
        this.properties = properties;
    }

    @Transactional
    public void recordSuccess(WifiConfiguration configuration, Instant attemptedAt) {
        configurationStore.save(configuration, WifiConfigurationUpdateSource.SCHEDULER);
        inventoryStore.markSuccess(
                configuration.cpeId(),
                attemptedAt,
                attemptedAt.plus(properties.freshnessTtl())
        );
    }

    @Transactional
    public void recordAttempt(String cpeId, CpeSyncStatus status, String errorMessage, Instant attemptedAt) {
        inventoryStore.markAttempt(cpeId, status, errorMessage, attemptedAt);
    }
}
