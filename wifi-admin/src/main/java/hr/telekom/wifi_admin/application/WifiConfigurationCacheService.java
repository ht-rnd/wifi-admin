package hr.telekom.wifi_admin.application;

import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
import hr.telekom.wifi_admin.application.port.WifiAuditLogStore;
import hr.telekom.wifi_admin.application.port.WifiConfigurationStore;
import hr.telekom.wifi_admin.config.WifiSyncProperties;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WifiConfigurationCacheService {

    private final WifiConfigurationStore configurationStore;
    private final CpeInventoryStore inventoryStore;
    private final WifiAuditLogStore auditLogStore;
    private final WifiSyncProperties syncProperties;
    private final Clock clock;

    public WifiConfigurationCacheService(
            WifiConfigurationStore configurationStore,
            CpeInventoryStore inventoryStore,
            WifiAuditLogStore auditLogStore,
            WifiSyncProperties syncProperties,
            Clock clock
    ) {
        this.configurationStore = configurationStore;
        this.inventoryStore = inventoryStore;
        this.auditLogStore = auditLogStore;
        this.syncProperties = syncProperties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<WifiConfiguration> findByCpeId(String cpeId) {
        return configurationStore.findByCpeId(cpeId);
    }

    @Transactional
    public WifiConfiguration saveAndMarkFresh(
            WifiConfiguration configuration,
            WifiConfigurationUpdateSource updateSource
    ) {
        return saveAndMarkFreshInternal(configuration, updateSource);
    }

    @Transactional
    public WifiConfiguration saveAndAuditUpdate(
            WifiConfiguration previousConfiguration,
            WifiConfiguration confirmedConfiguration,
            String correlationId
    ) {
        WifiConfiguration savedConfiguration = saveAndMarkFreshInternal(
                confirmedConfiguration,
                WifiConfigurationUpdateSource.PUT
        );
        auditLogStore.recordSuccessfulUpdate(previousConfiguration, savedConfiguration, correlationId);
        return savedConfiguration;
    }

    private WifiConfiguration saveAndMarkFreshInternal(
            WifiConfiguration configuration,
            WifiConfigurationUpdateSource updateSource
    ) {
        WifiConfiguration savedConfiguration = configurationStore.save(configuration, updateSource);
        Instant checkedAt = clock.instant();
        inventoryStore.markDiscoveredOrFresh(
                configuration.cpeId(),
                checkedAt,
                checkedAt.plus(syncProperties.freshnessTtl())
        );
        return savedConfiguration;
    }
}
