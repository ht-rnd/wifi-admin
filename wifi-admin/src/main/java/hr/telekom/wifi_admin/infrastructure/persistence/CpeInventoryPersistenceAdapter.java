package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
import hr.telekom.wifi_admin.domain.CpeInventoryItem;
import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CpeInventoryPersistenceAdapter implements CpeInventoryStore {

    private final CpeInventoryRepository repository;

    public CpeInventoryPersistenceAdapter(CpeInventoryRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CpeInventoryItem> findEnabled(Pageable pageable) {
        return repository.findByEnabledTrue(pageable)
                .map(entity -> new CpeInventoryItem(entity.getCpeId(), entity.isEnabled(), entity.getSyncPriority()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CpeInventoryItem> findDue(Instant now, Pageable pageable) {
        return repository.findDue(now, pageable)
                .map(entity -> new CpeInventoryItem(entity.getCpeId(), entity.isEnabled(), entity.getSyncPriority()));
    }

    @Override
    @Transactional
    public void markAttempt(String cpeId, CpeSyncStatus status, String errorMessage, Instant attemptedAt) {
        repository.findById(cpeId).ifPresent(entity -> entity.markAttempt(status, errorMessage, attemptedAt));
    }

    @Override
    @Transactional
    public void markSuccess(String cpeId, Instant attemptedAt, Instant nextSyncAt) {
        repository.findById(cpeId).ifPresent(entity -> entity.markSuccess(attemptedAt, nextSyncAt));
    }

    @Override
    @Transactional
    public void markDiscoveredOrFresh(String cpeId, Instant checkedAt, Instant nextSyncAt) {
        CpeInventoryEntity entity = repository.findById(cpeId)
                .orElseGet(() -> new CpeInventoryEntity(cpeId, true, 1_000, nextSyncAt));
        entity.markDiscoveredOrFresh(checkedAt, nextSyncAt);
        repository.save(entity);
    }
}
