package hr.telekom.wifi_admin.application.sync;
// Paket govori da je ova klasa dio application sync sloja.

import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
// Importuje enum koji opisuje rezultat sync-a za jedan CPE.
import java.util.concurrent.atomic.LongAdder;
// LongAdder je Java klasa za efikasno brojanje iz vise threadova.

public class SyncRunCounters {
    // Klasa skuplja zbirne brojeve jednog sync job-a.

    private final LongAdder total = new LongAdder();
    // Broji ukupan broj obradjenih CPE uredjaja.
    private final LongAdder success = new LongAdder();
    // Broji CPE uredjaje koji su uspjesno sinhronizovani.
    private final LongAdder notFound = new LongAdder();
    // Broji CPE uredjaje koje platforma ne poznaje.
    private final LongAdder failed = new LongAdder();
    // Broji CPE uredjaje koji su pali zbog greske platforme ili aplikacije.

    public void record(CpeSyncResult result) {
        // Prima rezultat obrade jednog CPE uredjaja.
        total.increment();
        // Uvecava ukupan broj obradjenih uredjaja.
        if (result.status() == CpeSyncStatus.SUCCESS) {
            // Provjerava da li je rezultat uspjesan.
            success.increment();
            // Uvecava brojac uspjesnih rezultata.
        } else if (result.status() == CpeSyncStatus.NOT_FOUND) {
            // Provjerava da li platforma nije nasla CPE.
            notFound.increment();
            // Uvecava brojac NOT_FOUND rezultata.
        } else if (result.status() == CpeSyncStatus.FAILED) {
            // Provjerava da li je obrada pala zbog greske.
            failed.increment();
            // Uvecava brojac neuspjesnih rezultata.
        }
        // Zatvara if/else blok.
    }
    // Zatvara record metodu.

    public long total() {
        // Vraca ukupan broj obradjenih CPE uredjaja.
        return total.sum();
        // LongAdder.sum vraca trenutnu vrijednost brojaca.
    }
    // Zatvara total metodu.

    public long success() {
        // Vraca broj uspjesnih CPE sync rezultata.
        return success.sum();
        // Vraca zbir iz success brojaca.
    }
    // Zatvara success metodu.

    public long notFound() {
        // Vraca broj CPE uredjaja koje platforma nije nasla.
        return notFound.sum();
        // Vraca zbir iz notFound brojaca.
    }
    // Zatvara notFound metodu.

    public long failed() {
        // Vraca broj neuspjesnih CPE sync rezultata.
        return failed.sum();
        // Vraca zbir iz failed brojaca.
    }
    // Zatvara failed metodu.
}
// Zatvara SyncRunCounters klasu.
