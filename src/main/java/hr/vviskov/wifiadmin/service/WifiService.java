package hr.vviskov.wifiadmin.service;

import hr.vviskov.wifiadmin.db.WifiConfigurationStore;
import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.WifiValidationException;
import hr.vviskov.wifiadmin.platform.WifiPlatformAdapter;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WifiService {

    private final WifiPlatformAdapter platform;
    private final WifiConfigurationStore store;

    public WifiConfiguration getConfiguration(String cpeId) {
        if (cpeId == null || cpeId.isBlank()) {
            throw new WifiValidationException("cpeId.blank", "cpeId must not be blank");
        }
        log.info("get configuration cpeId={}", cpeId);
        return store.findById(cpeId).orElseGet(() -> {
            log.info("cache miss for cpeId={}, fetching from platform", cpeId);
            WifiConfiguration fromPlatform = platform.getConfiguration(cpeId);
            store.save(fromPlatform);
            return fromPlatform;
        });
    }

    @Transactional
    public WifiConfiguration updateConfiguration(WifiConfiguration configuration) {
        Objects.requireNonNull(configuration, "configuration must not be null");
        validate(configuration);
        log.info("update configuration cpeId={}", configuration.cpeId());
        WifiConfiguration updated = platform.updateConfiguration(configuration);
        store.save(updated);
        return updated;
    }

    private void validate(WifiConfiguration configuration) {
        EncryptionType encryption = configuration.encryptionType();
        String password = configuration.password();
        boolean requiresPassword = encryption != null && encryption != EncryptionType.OPEN;
        if (requiresPassword && (password == null || password.isBlank())) {
            throw new WifiValidationException(
                    "password.required",
                    "password is required for encryption type %s".formatted(encryption.name()));
        }
        if (encryption == EncryptionType.OPEN && password != null && !password.isBlank()) {
            throw new WifiValidationException(
                    "password.forbidden",
                    "password must be empty for OPEN networks");
        }
    }
}
