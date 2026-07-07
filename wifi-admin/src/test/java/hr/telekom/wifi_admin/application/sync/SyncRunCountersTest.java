package hr.telekom.wifi_admin.application.sync;

import static org.assertj.core.api.Assertions.assertThat;

import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import org.junit.jupiter.api.Test;

class SyncRunCountersTest {

    @Test
    void aggregatesSyncResultsByStatus() {
        SyncRunCounters counters = new SyncRunCounters();

        counters.addResult(new CpeSyncResult("CPE_001", CpeSyncStatus.SUCCESS, null, 10));
        counters.addResult(new CpeSyncResult("CPE_002", CpeSyncStatus.NOT_FOUND, "missing", 20));
        counters.addResult(new CpeSyncResult("CPE_003", CpeSyncStatus.FAILED, "timeout", 30));

        assertThat(counters.total()).isEqualTo(3);
        assertThat(counters.success()).isEqualTo(1);
        assertThat(counters.notFound()).isEqualTo(1);
        assertThat(counters.failed()).isEqualTo(1);
    }
}
