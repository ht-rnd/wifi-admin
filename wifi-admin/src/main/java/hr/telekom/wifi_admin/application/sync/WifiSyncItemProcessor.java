package hr.telekom.wifi_admin.application.sync;
// Paket oznacava da je klasa dio sync application sloja.

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
// Exception za slucaj kada platforma kaze da CPE ne postoji.
import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
// Port za upis statusa u cpe_inventory.
import hr.telekom.wifi_admin.application.port.WifiConfigurationStore;
// Port za upis WiFi konfiguracije u cache bazu.
import hr.telekom.wifi_admin.application.port.WifiPlatformPort;
// Port prema platformi, bez znanja da je implementacija SOAP.
import hr.telekom.wifi_admin.config.WifiSyncProperties;
// Konfiguracija sync-a iz application.properties.
import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
// Enum statusa sync-a za jedan CPE.
import hr.telekom.wifi_admin.domain.WifiConfiguration;
// Domain model WiFi konfiguracije.
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
// Enum koji govori ko je azurirao lokalni cache.
import io.micrometer.core.instrument.Counter;
// Micrometer Counter broji dogadjaje.
import io.micrometer.core.instrument.MeterRegistry;
// MeterRegistry registruje metrike u Spring/Micrometer sistem.
import io.micrometer.core.instrument.Timer;
// Micrometer Timer mjeri trajanje operacija.
import java.time.Clock;
// Clock daje vrijeme i olaksava testiranje.
import java.time.Instant;
// Instant predstavlja tacan trenutak u vremenu.
import org.springframework.stereotype.Component;
// Spring anotacija za registraciju bean-a.
import org.springframework.transaction.annotation.Transactional;
// Spring anotacija za transakciju nad bazom.

@Component
// Spring automatski kreira ovu komponentu.
public class WifiSyncItemProcessor {
    // Klasa obradjuje jedan CPE ID u okviru sync job-a.

    private final WifiPlatformPort platformPort;
    // Port za dohvat WiFi konfiguracije sa platforme.
    private final WifiConfigurationStore configurationStore;
    // Port za snimanje WiFi konfiguracije u bazu.
    private final CpeInventoryStore inventoryStore;
    // Port za snimanje statusa u inventory.
    private final Clock clock;
    // Clock za vrijeme pokusaja sync-a.
    private final WifiSyncProperties properties;
    // Sync konfiguracija, ukljucujuci koliko dugo zapis smatramo svjezim.
    private final Timer syncTimer;
    // Timer metrika za trajanje obrade jednog CPE-a.
    private final Counter successCounter;
    // Counter metrika za uspjesne sync rezultate.
    private final Counter failedCounter;
    // Counter metrika za neuspjesne sync rezultate.
    private final Counter notFoundCounter;
    // Counter metrika za CPE uredjaje koje platforma ne nadje.

    public WifiSyncItemProcessor(
            // Konstruktor za dependency injection.
            WifiPlatformPort platformPort,
            // Platform port bean.
            WifiConfigurationStore configurationStore,
            // Configuration store bean.
            CpeInventoryStore inventoryStore,
            // Inventory store bean.
            Clock clock,
            // Clock bean.
            WifiSyncProperties properties,
            // Sync properties bean.
            MeterRegistry meterRegistry
            // Micrometer registry bean.
    ) {
        // Pocetak konstruktora.
        this.platformPort = platformPort;
        // Cuva platform port.
        this.configurationStore = configurationStore;
        // Cuva configuration store.
        this.inventoryStore = inventoryStore;
        // Cuva inventory store.
        this.clock = clock;
        // Cuva clock.
        this.properties = properties;
        // Cuva sync properties.
        this.syncTimer = Timer.builder("wifi.sync.duration").register(meterRegistry);
        // Registruje timer metriku za trajanje CPE sync-a.
        this.successCounter = Counter.builder("wifi.sync.success").register(meterRegistry);
        // Registruje brojac uspjesnih sync rezultata.
        this.failedCounter = Counter.builder("wifi.sync.failed").register(meterRegistry);
        // Registruje brojac neuspjesnih sync rezultata.
        this.notFoundCounter = Counter.builder("wifi.sync.not_found").register(meterRegistry);
        // Registruje brojac NOT_FOUND rezultata.
    }
    // Zatvara konstruktor.

    @Transactional
    // Sve bazne promjene za jedan CPE se izvrsavaju u transakciji.
    public CpeSyncResult syncOne(String cpeId) {
        // Obradjuje jedan CPE ID.
        long startedNanos = System.nanoTime();
        // Pamti pocetak mjerenja trajanja u nanosekundama.
        Instant attemptedAt = clock.instant();
        // Pamti vrijeme pokusaja sync-a.
        try {
            // Pocetak bloka u kojem ocekujemo uspjesan SOAP poziv.
            WifiConfiguration configuration = platformPort.getByCpeId(cpeId);
            // Dohvata konfiguraciju sa platforme preko port-a.
            configurationStore.save(configuration, WifiConfigurationUpdateSource.SCHEDULER);
            // Snima konfiguraciju u lokalni cache.
            inventoryStore.markSuccess(cpeId, attemptedAt, attemptedAt.plus(properties.freshnessTtl()));
            // U inventory tabeli biljezi uspjeh.
            long durationMs = durationMs(startedNanos);
            // Racuna trajanje obrade u milisekundama.
            syncTimer.record(java.time.Duration.ofMillis(durationMs));
            // Upisuje trajanje u Micrometer timer.
            successCounter.increment();
            // Uvecava brojac uspjeha.
            return CpeSyncResult.success(cpeId, durationMs);
            // Vraca uspjesan rezultat za agregaciju job-a.
        } catch (CpeNotFoundException exception) {
            // Hvata poslovni slucaj kada platforma ne poznaje CPE.
            long durationMs = durationMs(startedNanos);
            // Racuna trajanje obrade.
            inventoryStore.markAttempt(cpeId, CpeSyncStatus.NOT_FOUND, exception.getMessage(), attemptedAt);
            // U inventory tabelu upisuje NOT_FOUND status.
            syncTimer.record(java.time.Duration.ofMillis(durationMs));
            // Biljezi trajanje i za NOT_FOUND slucaj.
            notFoundCounter.increment();
            // Uvecava NOT_FOUND metriku.
            return CpeSyncResult.notFound(cpeId, exception.getMessage(), durationMs);
            // Vraca NOT_FOUND rezultat bez rusenja cijelog job-a.
        } catch (RuntimeException exception) {
            // Hvata tehnicke greske: timeout, platform down, neocekivana greska.
            long durationMs = durationMs(startedNanos);
            // Racuna trajanje obrade.
            inventoryStore.markAttempt(cpeId, CpeSyncStatus.FAILED, exception.getMessage(), attemptedAt);
            // U inventory tabelu upisuje FAILED status.
            syncTimer.record(java.time.Duration.ofMillis(durationMs));
            // Biljezi trajanje i za failed slucaj.
            failedCounter.increment();
            // Uvecava failed metriku.
            return CpeSyncResult.failed(cpeId, exception.getMessage(), durationMs);
            // Vraca FAILED rezultat bez prekidanja job-a za ostale CPE uredjaje.
        }
        // Zatvara try/catch blok.
    }
    // Zatvara syncOne metodu.

    private long durationMs(long startedNanos) {
        // Pomocna metoda za racunanje trajanja.
        return (System.nanoTime() - startedNanos) / 1_000_000;
        // Nanosekunde pretvara u milisekunde.
    }
    // Zatvara durationMs metodu.
}
// Zatvara WifiSyncItemProcessor klasu.
