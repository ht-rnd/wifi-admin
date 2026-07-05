package hr.telekom.wifi_admin.application.sync;

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
import hr.telekom.wifi_admin.application.port.WifiPlatformPort;
import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class WifiSyncItemProcessor {

    private final WifiPlatformPort platformPort;
    private final WifiSyncPersistenceService persistenceService;
    private final Clock clock;
    private final Timer syncTimer;
    private final Counter successCounter;
    private final Counter failedCounter;
    private final Counter notFoundCounter;

    public WifiSyncItemProcessor(
            WifiPlatformPort platformPort,
            WifiSyncPersistenceService persistenceService,
            Clock clock,
            MeterRegistry meterRegistry
    ) {
        this.platformPort = platformPort;
        this.persistenceService = persistenceService;
        this.clock = clock;
        this.syncTimer = Timer.builder("wifi.sync.duration").register(meterRegistry);
        this.successCounter = Counter.builder("wifi.sync.success").register(meterRegistry);
        this.failedCounter = Counter.builder("wifi.sync.failed").register(meterRegistry);
        this.notFoundCounter = Counter.builder("wifi.sync.not_found").register(meterRegistry);
    }

    public CpeSyncResult syncOne(String cpeId) {
        long startedNanos = System.nanoTime();
        Instant attemptedAt = clock.instant();
        try {
            WifiConfiguration configuration = platformPort.getByCpeId(cpeId);
            persistenceService.recordSuccess(configuration, attemptedAt);
            long durationMs = durationMs(startedNanos);
            syncTimer.record(java.time.Duration.ofMillis(durationMs));
            successCounter.increment();
            return CpeSyncResult.success(cpeId, durationMs);
        } catch (CpeNotFoundException exception) {
            long durationMs = durationMs(startedNanos);
            persistenceService.recordAttempt(cpeId, CpeSyncStatus.NOT_FOUND, exception.getMessage(), attemptedAt);
            syncTimer.record(java.time.Duration.ofMillis(durationMs));
            notFoundCounter.increment();
            return CpeSyncResult.notFound(cpeId, exception.getMessage(), durationMs);
        } catch (RuntimeException exception) {
            long durationMs = durationMs(startedNanos);
            persistenceService.recordAttempt(cpeId, CpeSyncStatus.FAILED, exception.getMessage(), attemptedAt);
            syncTimer.record(java.time.Duration.ofMillis(durationMs));
            failedCounter.increment();
            return CpeSyncResult.failed(cpeId, exception.getMessage(), durationMs);
        }
    }

    private long durationMs(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000;
    }
}