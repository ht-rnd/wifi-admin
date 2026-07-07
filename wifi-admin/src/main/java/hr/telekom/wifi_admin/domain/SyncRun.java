package hr.telekom.wifi_admin.domain;

import hr.telekom.wifi_admin.domain.enums.SyncRunSource;
import hr.telekom.wifi_admin.domain.enums.SyncRunStatus;

import java.time.Instant;

public record SyncRun(
        Long id,
        SyncRunSource source,
        SyncRunStatus status,
        Instant startedAt,
        Instant finishedAt,
        long totalCount,
        long successCount,
        long notFoundCount,
        long failedCount
) {
}
