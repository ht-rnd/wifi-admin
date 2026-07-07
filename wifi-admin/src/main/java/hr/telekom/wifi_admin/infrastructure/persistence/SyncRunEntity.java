package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.domain.enums.SyncRunSource;
import hr.telekom.wifi_admin.domain.enums.SyncRunStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "sync_run")
public class SyncRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 40)
    private SyncRunSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private SyncRunStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "total_count", nullable = false)
    private long totalCount;

    @Column(name = "success_count", nullable = false)
    private long successCount;

    @Column(name = "not_found_count", nullable = false)
    private long notFoundCount;

    @Column(name = "failed_count", nullable = false)
    private long failedCount;

    protected SyncRunEntity() {
    }

    public SyncRunEntity(SyncRunSource source, Instant startedAt) {
        this.source = source;
        this.status = SyncRunStatus.RUNNING;
        this.startedAt = startedAt;
    }

    public void complete(Instant finishedAt, long totalCount, long successCount, long notFoundCount, long failedCount) {
        this.status = SyncRunStatus.COMPLETED;
        this.finishedAt = finishedAt;
        this.totalCount = totalCount;
        this.successCount = successCount;
        this.notFoundCount = notFoundCount;
        this.failedCount = failedCount;
    }

    public Long getId() {
        return id;
    }

    public SyncRunSource getSource() {
        return source;
    }

    public SyncRunStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public long getSuccessCount() {
        return successCount;
    }

    public long getNotFoundCount() {
        return notFoundCount;
    }

    public long getFailedCount() {
        return failedCount;
    }
}
