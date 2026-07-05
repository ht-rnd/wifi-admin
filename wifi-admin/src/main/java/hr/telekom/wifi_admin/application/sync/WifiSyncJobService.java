package hr.telekom.wifi_admin.application.sync;
// Paket oznacava da je klasa dio application sloja za sync logiku.

import hr.telekom.wifi_admin.application.port.CpeInventoryStore;
// Port za citanje CPE inventory podataka bez direktne zavisnosti od JPA.
import hr.telekom.wifi_admin.application.port.SyncRunStore;
// Port za upis i citanje sync_run historije.
import hr.telekom.wifi_admin.config.WifiSyncProperties;
// Konfiguracija sync job-a iz application.properties.
import hr.telekom.wifi_admin.domain.CpeInventoryItem;
// Domain model jednog CPE inventory reda.
import hr.telekom.wifi_admin.domain.SyncRun;
// Domain model jednog sync run-a.
import hr.telekom.wifi_admin.domain.enums.SyncRunSource;
// Enum koji govori da li je sync STARTUP ili SCHEDULED.
import java.util.List;
// Java List za kolekcije CPE uredjaja i future rezultata.
import java.time.Instant;
// Instant predstavlja trenutak prema kojem trazimo CPE uredjaje spremne za sync.
import java.util.concurrent.CompletableFuture;
// Java alat za asinhrono izvrsavanje zadataka.
import java.util.concurrent.Executor;
// Interfejs za thread pool koji izvrsava sync zadatke.
import org.slf4j.Logger;
// SLF4J logger interfejs za logovanje.
import org.slf4j.LoggerFactory;
// Factory koji pravi logger za ovu klasu.
import org.springframework.beans.factory.annotation.Qualifier;
// Qualifier govori Spring-u koji tacno Executor bean treba ubaciti.
import org.springframework.data.domain.Page;
// Spring Data Page predstavlja jednu stranicu rezultata iz baze.
import org.springframework.data.domain.PageRequest;
// Spring Data PageRequest definise page number, page size i sort.
import org.springframework.data.domain.Sort;
// Spring Data Sort definise redoslijed citanja iz baze.
import org.springframework.stereotype.Service;
// Spring anotacija koja registruje klasu kao service bean.

@Service
// Spring ce ovu klasu automatski kreirati i ubacivati gdje treba.
public class WifiSyncJobService {
    // Service koji orkestrira veliki inventory sync job.

    private static final Logger log = LoggerFactory.getLogger(WifiSyncJobService.class);
    // Logger za strukturisane poruke o pocetku, item rezultatima i kraju job-a.

    private final CpeInventoryStore inventoryStore;
    // Port za citanje CPE uredjaja iz inventory tabele.
    private final SyncRunStore syncRunStore;
    // Port za rad sa sync_run tabelom.
    private final WifiSyncItemProcessor itemProcessor;
    // Komponenta koja zna obraditi jedan CPE ID.
    private final WifiSyncProperties properties;
    // Konfiguracija: page size, concurrency, max items itd.
    private final Executor wifiSyncExecutor;
    // Thread pool koji ogranicava broj paralelnih CPE obrada.
    private final Executor wifiSyncJobExecutor;
    // Poseban thread pool za orkestraciju job-a, da item executor ne blokira sam sebe.

    public WifiSyncJobService(
            // Konstruktor kroz koji Spring ubacuje zavisnosti.
            CpeInventoryStore inventoryStore,
            // Inventory store implementacija.
            SyncRunStore syncRunStore,
            // Sync run store implementacija.
            WifiSyncItemProcessor itemProcessor,
            // Processor za jedan CPE.
            WifiSyncProperties properties,
            // Sync konfiguracija iz properties fajla.
            @Qualifier("wifiSyncExecutor") Executor wifiSyncExecutor,
            // Executor/thread pool za paralelnu obradu.
            @Qualifier("wifiSyncJobExecutor") Executor wifiSyncJobExecutor
            // Executor/thread pool za pozadinsko pokretanje cijelog job-a.
    ) {
        // Pocetak konstruktora.
        this.inventoryStore = inventoryStore;
        // Cuva inventory store u field.
        this.syncRunStore = syncRunStore;
        // Cuva sync run store u field.
        this.itemProcessor = itemProcessor;
        // Cuva item processor u field.
        this.properties = properties;
        // Cuva konfiguraciju u field.
        this.wifiSyncExecutor = wifiSyncExecutor;
        // Cuva executor u field.
        this.wifiSyncJobExecutor = wifiSyncJobExecutor;
        // Cuva job executor u field.
    }
    // Zatvara konstruktor.

    public SyncRun startAsync(SyncRunSource source) {
        // Pokrece sync job asinhrono i odmah vraca sync run.
        SyncRun run = syncRunStore.start(source);
        // Kreira RUNNING red u sync_run tabeli.
        CompletableFuture.runAsync(() -> runSync(run), wifiSyncJobExecutor);
        // Pokrece stvarni posao u posebnom job executor-u, bez common pool-a.
        return run;
        // Vraca sync run caller-u, npr. controller-u.
    }
    // Zatvara startAsync metodu.

    public SyncRun runSync(SyncRunSource source) {
        // Pokrece sync sinhrono, korisno za testove ili direktno izvrsavanje.
        SyncRun run = syncRunStore.start(source);
        // Kreira novi sync_run red.
        return runSync(run);
        // Izvrsava job i vraca zavrsen sync run.
    }
    // Zatvara public runSync metodu.

    private SyncRun runSync(SyncRun run) {
        // Privatna metoda koja izvrsava stvarni sync za dati run.
        SyncRunCounters counters = new SyncRunCounters();
        // Brojaci za total, success, not found i failed.
        int processed = 0;
        // Broji koliko CPE uredjaja je obradjeno u ovom run-u.

        log.info("Starting WiFi sync job id={} source={}", run.id(), run.source());
        // Loguje pocetak job-a sa id-em i source-om.

        while (processed < properties.maxItemsPerRun()) {
            // Petlja ide dok postoje due kandidati i dok nije dostignut max limit.
            int remaining = properties.maxItemsPerRun() - processed;
            // Racuna koliko jos itema ovaj run smije obraditi.
            int batchSize = Math.min(properties.pageSize(), remaining);
            // Batch ne smije biti veci od page size-a ni od preostalog limita.
            PageRequest pageRequest = PageRequest.of(
                    // Pravi page request za citanje iz baze.
                    0,
                    // Uvijek cita prvu stranicu jer se due skup mijenja tokom obrade.
                    batchSize,
                    // Velicina batch-a.
                    Sort.by("syncPriority").ascending().and(Sort.by("cpeId").ascending())
                    // Stabilno sortira po prioritetu i CPE ID-ju.
            );
            // Zatvara PageRequest.of poziv.
            Page<CpeInventoryItem> page = inventoryStore.findDue(Instant.now(), pageRequest);
            // Cita jednu stranicu enabled CPE uredjaja kojima je next_sync_at dosao na red.
            List<CpeInventoryItem> items = page.getContent();
            // Uzima konkretne CPE iteme iz Page objekta.
            if (items.isEmpty()) {
                // Ako nema due kandidata, job je zavrsio.
                break;
                // Izlazi iz while petlje.
            }
            // Zatvara if blok.
            List<CompletableFuture<CpeSyncResult>> futures = items.stream()
                    // Pokrece stream preko CPE itema u trenutnoj stranici.
                    .limit(remaining)
                    // Pazi da job ne predje maksimalan broj itema po run-u.
                    .map(item -> CompletableFuture.supplyAsync(
                            // Za svaki item pravi async task.
                            () -> itemProcessor.syncOne(item.cpeId()),
                            // Task poziva sync za jedan CPE ID.
                            wifiSyncExecutor
                            // Task se izvrsava u kontrolisanom thread poolu.
                    ))
                    // Zatvara supplyAsync poziv.
                    .toList();
                    // Skuplja sve future taskove u listu.

            futures.stream()
                    // Stream preko async taskova.
                    .map(CompletableFuture::join)
                    // Ceka da se task zavrsi i uzima rezultat.
                    .peek(result -> log.info(
                            // Loguje rezultat jednog CPE sync-a.
                            "WiFi sync item runId={} cpeId={} status={} durationMs={} error={}",
                            // Template log poruke.
                            run.id(),
                            // ID sync run-a.
                            result.cpeId(),
                            // CPE ID koji je obradjen.
                            result.status(),
                            // Status obrade.
                            result.durationMs(),
                            // Trajanje obrade.
                            result.errorMessage()
                            // Poruka greske ako postoji.
                    ))
                    // Zatvara log.info poziv.
                    .forEach(counters::record);
                    // Svaki rezultat dodaje u agregirane brojace.

            processed += futures.size();
            // Uvecava broj obradjenih CPE uredjaja.
        }
        // Zatvara while petlju.

        SyncRun completed = syncRunStore.complete(
                // Zavrsava sync run u bazi.
                run.id(),
                // ID sync run-a koji treba zatvoriti.
                counters.total(),
                // Ukupan broj obradjenih CPE uredjaja.
                counters.success(),
                // Broj uspjesnih rezultata.
                counters.notFound(),
                // Broj NOT_FOUND rezultata.
                counters.failed()
                // Broj FAILED rezultata.
        );
        // Zatvara complete poziv.
        log.info(
                // Loguje kraj job-a.
                "Completed WiFi sync job id={} total={} success={} notFound={} failed={}",
                // Template log poruke.
                completed.id(),
                // ID zavrsenog sync run-a.
                completed.totalCount(),
                // Ukupan broj.
                completed.successCount(),
                // Broj uspjesnih.
                completed.notFoundCount(),
                // Broj not found.
                completed.failedCount()
                // Broj failed.
        );
        // Zatvara log.info poziv.
        return completed;
        // Vraca zavrsen sync run domain objekat.
    }
    // Zatvara private runSync metodu.
}
// Zatvara WifiSyncJobService klasu.
