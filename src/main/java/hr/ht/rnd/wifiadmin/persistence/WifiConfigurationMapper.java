package hr.ht.rnd.wifiadmin.persistence;

import hr.ht.rnd.wifiadmin.api.WifiConfiguration;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
public class WifiConfigurationMapper {
    private final Clock clock;

    public WifiConfigurationMapper(Clock clock) {
        this.clock = clock;
    }

    public WifiConfigurationEntity toEntity(WifiConfiguration configuration) {
        return new WifiConfigurationEntity(configuration.cpeId(), configuration.wifiBand(), configuration.ssid(),
                configuration.effectiveEncryptionType(), configuration.password(), clock.instant());
    }

    public WifiConfiguration toApi(WifiConfigurationEntity entity) {
        return new WifiConfiguration(entity.getCpeId(), entity.getWifiBand(), entity.getSsid(),
                entity.getEncryptionType(), entity.getPassword());
    }
}
