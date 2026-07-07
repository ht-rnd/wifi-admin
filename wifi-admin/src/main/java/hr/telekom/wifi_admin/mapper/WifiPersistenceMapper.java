package hr.telekom.wifi_admin.mapper;

import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import hr.telekom.wifi_admin.infrastructure.persistence.WifiConfigurationEntity;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class WifiPersistenceMapper {

    private final Clock clock;

    public WifiPersistenceMapper(Clock clock) {
        this.clock = clock;
    }

    public WifiConfiguration toDomain(WifiConfigurationEntity entity) {
        return new WifiConfiguration(
                entity.getCpeId(),
                entity.getWifiBand(),
                entity.getSsid(),
                entity.getEncryptionType(),
                entity.getPassword()
        );
    }

    public WifiConfigurationEntity toEntity(WifiConfiguration configuration,
                                            WifiConfigurationUpdateSource updateSource,
                                            Instant checkedAt,
                                            Instant changedAt,
                                            String configHash) {
        return WifiConfigurationEntity.fromSnapshot(new WifiConfigurationEntity.Snapshot(
                configuration.cpeId(),
                configuration.wifiBand(),
                configuration.ssid(),
                configuration.encryptionType(),
                configuration.password(),
                clock.instant(),
                checkedAt,
                changedAt,
                updateSource,
                configHash
        ));
    }
}
