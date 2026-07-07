package hr.telekom.wifi_admin.application.port;

import hr.telekom.wifi_admin.domain.CpeInventoryItem;
import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CpeInventoryStore {

    Page<CpeInventoryItem> findEnabled(Pageable pageable);

    Page<CpeInventoryItem> findDue(Instant now, Pageable pageable);

    void markAttempt(String cpeId, CpeSyncStatus status, String errorMessage, Instant attemptedAt);

    void markSuccess(String cpeId, Instant attemptedAt, Instant nextSyncAt);

    void markDiscoveredOrFresh(String cpeId, Instant checkedAt, Instant nextSyncAt);
}
