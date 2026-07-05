package hr.telekom.wifi_admin.application.sync;

import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import java.util.concurrent.atomic.LongAdder;

public class SyncRunCounters {

    private final LongAdder total = new LongAdder();
    private final LongAdder success = new LongAdder();
    private final LongAdder notFound = new LongAdder();
    private final LongAdder failed = new LongAdder();

    public void addResult(CpeSyncResult result) {
        total.increment();
        if (result.status() == CpeSyncStatus.SUCCESS) {
            success.increment();
        } else if (result.status() == CpeSyncStatus.NOT_FOUND) {
            notFound.increment();
        } else if (result.status() == CpeSyncStatus.FAILED) {
            failed.increment();
        }
    }

    public long total() {
        return total.sum();
    }

    public long success() {
        return success.sum();
    }

    public long notFound() {
        return notFound.sum();
    }

    public long failed() {
        return failed.sum();
    }
}