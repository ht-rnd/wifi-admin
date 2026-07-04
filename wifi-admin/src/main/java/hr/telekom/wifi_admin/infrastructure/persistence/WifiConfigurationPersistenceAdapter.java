package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.application.port.WifiConfigurationStore;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import hr.telekom.wifi_admin.mapper.WifiPersistenceMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class WifiConfigurationPersistenceAdapter implements WifiConfigurationStore {

    private final WifiConfigurationRepository repository;
    private final WifiPersistenceMapper mapper;
    private final Clock clock;

    public WifiConfigurationPersistenceAdapter(WifiConfigurationRepository repository, WifiPersistenceMapper mapper,
                                               Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public Optional<WifiConfiguration> findByCpeId(String cpeId) {
        return repository.findById(cpeId).map(mapper::toDomain);
    }

    @Override
    public Page<WifiConfiguration> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public WifiConfiguration save(WifiConfiguration configuration, WifiConfigurationUpdateSource updateSource) {
        Instant checkedAt = clock.instant();
        String configHash = hash(configuration);
        Instant changedAt = repository.findById(configuration.cpeId())
                .filter(existing -> existing.getConfigHash().equals(configHash))
                .map(WifiConfigurationEntity::getLastChangedAt)
                .orElse(checkedAt);

        WifiConfigurationEntity saved = repository.save(mapper.toEntity(
                configuration,
                updateSource,
                checkedAt,
                changedAt,
                configHash
        ));
        return mapper.toDomain(saved);
    }

    private String hash(WifiConfiguration configuration) {
        String value = String.join("|",
                configuration.cpeId(),
                configuration.wifiBand().name(),
                configuration.ssid(),
                configuration.encryptionType().name(),
                configuration.password() == null ? "" : configuration.password()
        );
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 hash algorithm is not available", exception);
        }
    }
}
