package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.application.port.WifiAuditLogStore;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import java.time.Clock;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WifiAuditLogPersistenceAdapter implements WifiAuditLogStore {

    private final WifiAuditLogRepository repository;
    private final Clock clock;

    public WifiAuditLogPersistenceAdapter(WifiAuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void recordSuccessfulUpdate(WifiConfiguration before, WifiConfiguration after, String correlationId) {
        repository.save(WifiAuditLogEntity.successfulUpdate(new WifiAuditLogEntity.SuccessfulUpdate(
                after.cpeId(),
                before == null ? null : before.ssid(),
                after.ssid(),
                before == null ? null : before.encryptionType(),
                after.encryptionType(),
                passwordChanged(before, after),
                correlationId,
                clock.instant()
        )));
    }

    private boolean passwordChanged(WifiConfiguration before, WifiConfiguration after) {
        return before == null || !Objects.equals(before.password(), after.password());
    }
}
