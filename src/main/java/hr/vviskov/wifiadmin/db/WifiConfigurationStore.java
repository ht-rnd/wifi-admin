package hr.vviskov.wifiadmin.db;

import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WifiConfigurationStore {

    private final WifiConfigurationRepository repository;
    private final PasswordEncryptor encryptor;

    public Optional<WifiConfiguration> findById(String cpeId) {
        return repository.findById(cpeId).map(this::toDecryptedDomain);
    }

    public void save(WifiConfiguration configuration) {
        repository.save(WifiConfigurationEntity.from(withEncryptedPassword(configuration)));
    }

    public List<String> findCpeIds(int limit) {
        return repository.findCpeIds(limit);
    }

    private WifiConfiguration withEncryptedPassword(WifiConfiguration c) {
        return new WifiConfiguration(c.cpeId(), c.wifiBand(), c.ssid(), c.encryptionType(),
                encryptor.encrypt(c.password()));
    }

    private WifiConfiguration toDecryptedDomain(WifiConfigurationEntity entity) {
        WifiConfiguration raw = entity.toDomain();
        return new WifiConfiguration(raw.cpeId(), raw.wifiBand(), raw.ssid(), raw.encryptionType(),
                encryptor.decrypt(raw.password()));
    }
}
