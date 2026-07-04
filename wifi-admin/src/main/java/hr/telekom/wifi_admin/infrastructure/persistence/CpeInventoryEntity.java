package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "cpe_inventory")
public class CpeInventoryEntity {

    @Id
    @Column(name = "cpe_id", nullable = false, length = 80)
    private String cpeId;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "sync_priority", nullable = false)
    private int syncPriority;

    @Column(name = "last_sync_attempt_at")
    private Instant lastSyncAttemptAt;

    @Column(name = "last_sync_success_at")
    private Instant lastSyncSuccessAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_sync_status", length = 40)
    private CpeSyncStatus lastSyncStatus;

    @Column(name = "last_sync_error", length = 500)
    private String lastSyncError;

    @Column(name = "next_sync_at")
    private Instant nextSyncAt;

    protected CpeInventoryEntity() {
    }

    public CpeInventoryEntity(String cpeId, boolean enabled, int syncPriority) {
        this.cpeId = cpeId;
        this.enabled = enabled;
        this.syncPriority = syncPriority;
    }

    public CpeInventoryEntity(String cpeId, boolean enabled, int syncPriority, Instant nextSyncAt) {
        this.cpeId = cpeId;
        this.enabled = enabled;
        this.syncPriority = syncPriority;
        this.nextSyncAt = nextSyncAt;
    }

    public String getCpeId() {
        return cpeId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getSyncPriority() {
        return syncPriority;
    }

    public Instant getNextSyncAt() {
        return nextSyncAt;
    }

    public void markAttempt(CpeSyncStatus status, String errorMessage, Instant attemptedAt) {
        this.lastSyncAttemptAt = attemptedAt;
        this.lastSyncStatus = status;
        this.lastSyncError = trimError(errorMessage);
    }

    public void markSuccess(Instant attemptedAt, Instant nextSyncAt) {
        this.lastSyncAttemptAt = attemptedAt;
        this.lastSyncSuccessAt = attemptedAt;
        this.lastSyncStatus = CpeSyncStatus.SUCCESS;
        this.lastSyncError = null;
        this.nextSyncAt = nextSyncAt;
    }

    public void markDiscoveredOrFresh(Instant checkedAt, Instant nextSyncAt) {
        this.enabled = true;
        this.lastSyncAttemptAt = checkedAt;
        this.lastSyncSuccessAt = checkedAt;
        this.lastSyncStatus = CpeSyncStatus.SUCCESS;
        this.lastSyncError = null;
        this.nextSyncAt = nextSyncAt;
    }

    private String trimError(String errorMessage) {
        if (errorMessage == null) {
            return null;
        }
        return errorMessage.length() <= 500 ? errorMessage : errorMessage.substring(0, 500);
    }
}
