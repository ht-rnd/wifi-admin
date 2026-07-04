package hr.telekom.wifi_admin.application.port;

import hr.telekom.wifi_admin.domain.SyncRun;
import hr.telekom.wifi_admin.domain.enums.SyncRunSource;

public interface SyncRunStore {

    SyncRun start(SyncRunSource source);

    SyncRun complete(Long runId, long totalCount, long successCount, long notFoundCount, long failedCount);
}
