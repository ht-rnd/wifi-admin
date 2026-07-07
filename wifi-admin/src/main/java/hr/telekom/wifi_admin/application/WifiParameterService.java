package hr.telekom.wifi_admin.application;

import hr.telekom.wifi_admin.api.dto.WifiConfigurationRequest;
import hr.telekom.wifi_admin.api.dto.WifiConfigurationResponse;
import hr.telekom.wifi_admin.application.port.CpeAccessPolicy;
import hr.telekom.wifi_admin.application.port.WifiPlatformPort;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import hr.telekom.wifi_admin.mapper.WifiApiMapper;
import hr.telekom.wifi_admin.observability.CorrelationId;
import org.springframework.stereotype.Service;

@Service
public class WifiParameterService {

    private final WifiConfigurationValidator validator;
    private final WifiPlatformPort platformPort;
    private final WifiConfigurationCacheService cacheService;
    private final CpeAccessPolicy accessPolicy;
    private final WifiApiMapper mapper;

    public WifiParameterService(
            WifiConfigurationValidator validator,
            WifiPlatformPort platformPort,
            WifiConfigurationCacheService cacheService,
            CpeAccessPolicy accessPolicy,
            WifiApiMapper mapper
    ) {
        this.validator = validator;
        this.platformPort = platformPort;
        this.cacheService = cacheService;
        this.accessPolicy = accessPolicy;
        this.mapper = mapper;
    }

    public WifiConfigurationResponse getWifiParameter(String cpeId) {
        String normalizedCpeId = cpeId.trim();
        accessPolicy.assertCanAccess(normalizedCpeId);
        WifiConfiguration configuration = cacheService.findByCpeId(normalizedCpeId)
                .orElseGet(() -> loadFromPlatformAndCache(normalizedCpeId, WifiConfigurationUpdateSource.GET_FALLBACK));
        return mapper.toResponse(configuration);
    }

    public WifiConfigurationResponse updateWifiParameter(WifiConfigurationRequest request) {
        WifiConfiguration requestedConfiguration = mapper.toDomain(request);
        accessPolicy.assertCanAccess(requestedConfiguration.cpeId());
        validator.validate(requestedConfiguration);
        WifiConfiguration previousConfiguration = cacheService.findByCpeId(requestedConfiguration.cpeId())
                .orElse(null);

        WifiConfiguration confirmedConfiguration = platformPort.update(requestedConfiguration);
        WifiConfiguration savedConfiguration = cacheService.saveAndAuditUpdate(
                previousConfiguration,
                confirmedConfiguration,
                CorrelationId.current()
        );

        return mapper.toResponse(savedConfiguration);
    }

    private WifiConfiguration loadFromPlatformAndCache(String cpeId, WifiConfigurationUpdateSource updateSource) {
        WifiConfiguration configuration = platformPort.getByCpeId(cpeId);
        return cacheService.saveAndMarkFresh(configuration, updateSource);
    }
}
