package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.application.port.SyncRunStore;
import hr.telekom.wifi_admin.domain.SyncRun;
import hr.telekom.wifi_admin.domain.enums.SyncRunSource;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SyncRunPersistenceAdapter implements SyncRunStore {

    private final SyncRunRepository repository;
    private final Clock clock;

    public SyncRunPersistenceAdapter(SyncRunRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public SyncRun start(SyncRunSource source) {
        return toDomain(repository.save(new SyncRunEntity(source, clock.instant())));
    }

    @Override
    @Transactional
    public SyncRun complete(Long runId, long totalCount, long successCount, long notFoundCount, long failedCount) {
        SyncRunEntity entity = repository.findById(runId)
                .orElseThrow(() -> new IllegalStateException("Sync run not found: " + runId));
        entity.complete(clock.instant(), totalCount, successCount, notFoundCount, failedCount);
        return toDomain(entity);
    }

    private SyncRun toDomain(SyncRunEntity entity) {
        return new SyncRun(
                entity.getId(),
                entity.getSource(),
                entity.getStatus(),
                entity.getStartedAt(),
                entity.getFinishedAt(),
                entity.getTotalCount(),
                entity.getSuccessCount(),
                entity.getNotFoundCount(),
                entity.getFailedCount()
        );
    }
}
