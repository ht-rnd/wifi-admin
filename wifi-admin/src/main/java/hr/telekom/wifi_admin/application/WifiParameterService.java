package hr.telekom.wifi_admin.application;

import hr.telekom.wifi_admin.api.dto.WifiConfigurationRequest;
import hr.telekom.wifi_admin.api.dto.WifiConfigurationResponse;
import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
import hr.telekom.wifi_admin.application.port.CpeAccessPolicy;
import hr.telekom.wifi_admin.application.port.WifiAuditLogStore;
import hr.telekom.wifi_admin.application.port.WifiConfigurationStore;
import hr.telekom.wifi_admin.application.port.WifiPlatformPort;
import hr.telekom.wifi_admin.config.WifiSyncProperties;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import hr.telekom.wifi_admin.mapper.WifiApiMapper;
import hr.telekom.wifi_admin.observability.CorrelationId;
import java.time.Clock;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WifiParameterService {

    private final WifiConfigurationValidator validator;
    private final WifiPlatformPort platformPort;
    private final WifiConfigurationStore configurationStore;
    private final CpeInventoryStore inventoryStore;
    private final CpeAccessPolicy accessPolicy;
    private final WifiAuditLogStore auditLogStore;
    private final WifiApiMapper mapper;
    private final WifiSyncProperties syncProperties;
    private final Clock clock;

    public WifiParameterService(
            WifiConfigurationValidator validator,
            WifiPlatformPort platformPort,
            WifiConfigurationStore configurationStore,
            CpeInventoryStore inventoryStore,
            CpeAccessPolicy accessPolicy,
            WifiAuditLogStore auditLogStore,
            WifiApiMapper mapper,
            WifiSyncProperties syncProperties,
            Clock clock
    ) {
        this.validator = validator;
        this.platformPort = platformPort;
        this.configurationStore = configurationStore;
        this.inventoryStore = inventoryStore;
        this.accessPolicy = accessPolicy;
        this.auditLogStore = auditLogStore;
        this.mapper = mapper;
        this.syncProperties = syncProperties;
        this.clock = clock;
    }

    @Transactional
    public WifiConfigurationResponse getWifiParameter(String cpeId) {
        String normalizedCpeId = cpeId.trim();
        accessPolicy.assertCanAccess(normalizedCpeId);
        WifiConfiguration configuration = configurationStore.findByCpeId(normalizedCpeId)
                .orElseGet(() -> loadFromPlatformAndCache(normalizedCpeId, WifiConfigurationUpdateSource.GET_FALLBACK));
        return mapper.toResponse(configuration);
    }

    @Transactional(readOnly = true)
    public Page<WifiConfigurationResponse> getWifiParameters(Pageable pageable) {
        return configurationStore.findAll(pageable).map(mapper::toResponse);
    }

    @Transactional
    public WifiConfigurationResponse updateWifiParameter(WifiConfigurationRequest request) {
        WifiConfiguration requestedConfiguration = mapper.toDomain(request);
        accessPolicy.assertCanAccess(requestedConfiguration.cpeId());
        validator.validate(requestedConfiguration);
        WifiConfiguration previousConfiguration = configurationStore.findByCpeId(requestedConfiguration.cpeId())
                .orElse(null);

        WifiConfiguration confirmedConfiguration = platformPort.update(requestedConfiguration);
        WifiConfiguration savedConfiguration = saveAndMarkFresh(confirmedConfiguration, WifiConfigurationUpdateSource.PUT);
        auditLogStore.recordSuccessfulUpdate(previousConfiguration, savedConfiguration, CorrelationId.current());

        return mapper.toResponse(savedConfiguration);
    }

    private WifiConfiguration loadFromPlatformAndCache(String cpeId, WifiConfigurationUpdateSource updateSource) {
        WifiConfiguration configuration = platformPort.getByCpeId(cpeId);
        return saveAndMarkFresh(configuration, updateSource);
    }

    private WifiConfiguration saveAndMarkFresh(WifiConfiguration configuration, WifiConfigurationUpdateSource updateSource) {
        WifiConfiguration savedConfiguration = configurationStore.save(configuration, updateSource);
        Instant checkedAt = clock.instant();
        inventoryStore.markDiscoveredOrFresh(configuration.cpeId(), checkedAt, checkedAt.plus(syncProperties.freshnessTtl()));
        return savedConfiguration;
    }
}
