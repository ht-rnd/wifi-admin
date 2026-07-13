package hr.telekom.wifi.persistence;

import hr.telekom.wifi.domain.WifiConfiguration;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;

/**
 * Persistence gateway translating between the domain model and
 * {@link WifiConfigurationEntity}. Used by the database-backed reader and the
 * sync scheduler.
 */
@Component
public class WifiConfigurationStore {

    private final WifiConfigurationRepository repository;
    private final Clock clock;

    public WifiConfigurationStore(WifiConfigurationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public Optional<WifiConfiguration> findByCpeId(String cpeId) {
        return repository.findById(cpeId).map(WifiConfigurationStore::toDomain);
    }

    public WifiConfiguration save(WifiConfiguration config) {
        WifiConfigurationEntity entity = new WifiConfigurationEntity(
                config.cpeId(), config.wifiBand(), config.ssid(),
                config.encryptionType(), config.password(), clock.instant());
        return toDomain(repository.save(entity));
    }

    private static WifiConfiguration toDomain(WifiConfigurationEntity entity) {
        return new WifiConfiguration(
                entity.getCpeId(), entity.getWifiBand(), entity.getSsid(),
                entity.getEncryptionType(), entity.getPassword());
    }
}
