package hr.telekom.wifi_admin.application.sync;
// Paket govori da ovaj rezultat pripada sync application sloju.

import hr.telekom.wifi_admin.domain.enums.CpeSyncStatus;
// Importuje enum koji opisuje status obrade jednog CPE-a.

public record CpeSyncResult(
        // Java record automatski pravi immutable DTO, konstruktor i gettere.
        String cpeId,
        // CPE ID koji je obradjen.
        CpeSyncStatus status,
        // Status obrade: SUCCESS, NOT_FOUND ili FAILED.
        String errorMessage,
        // Poruka greske ako obrada nije uspjesna.
        long durationMs
        // Trajanje obrade jednog CPE-a u milisekundama.
) {
    // Pocetak tijela record-a, gdje dodajemo factory metode.
    public static CpeSyncResult success(String cpeId, long durationMs) {
        // Factory metoda za uspjesan rezultat.
        return new CpeSyncResult(cpeId, CpeSyncStatus.SUCCESS, null, durationMs);
        // Vraca rezultat sa SUCCESS statusom i bez greske.
    }
    // Zatvara success factory metodu.

    public static CpeSyncResult notFound(String cpeId, String errorMessage, long durationMs) {
        // Factory metoda za slucaj kada platforma ne nadje CPE.
        return new CpeSyncResult(cpeId, CpeSyncStatus.NOT_FOUND, errorMessage, durationMs);
        // Vraca rezultat sa NOT_FOUND statusom i porukom greske.
    }
    // Zatvara notFound factory metodu.

    public static CpeSyncResult failed(String cpeId, String errorMessage, long durationMs) {
        // Factory metoda za tehnicki neuspjesnu obradu.
        return new CpeSyncResult(cpeId, CpeSyncStatus.FAILED, errorMessage, durationMs);
        // Vraca rezultat sa FAILED statusom i porukom greske.
    }
    // Zatvara failed factory metodu.
}
// Zatvara CpeSyncResult record.
