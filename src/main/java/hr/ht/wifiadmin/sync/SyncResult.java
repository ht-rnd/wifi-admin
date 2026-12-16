package hr.ht.wifiadmin.sync;

/**
 * Ishod jednog pokretanja sinkronizacije.
 *
 * @param updated osvježeni zapisi
 * @param removed obrisani zapisi (CPE više ne postoji na platformi)
 * @param failed  zapisi koji nisu osvježeni zbog greške platforme (pokušat će se ponovno sljedeći put)
 */
public record SyncResult(int updated, int removed, int failed) {
}
