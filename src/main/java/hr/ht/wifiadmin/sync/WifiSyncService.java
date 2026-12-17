package hr.ht.wifiadmin.sync;

import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.persistence.WifiConfigurationEntity;
import hr.ht.wifiadmin.persistence.WifiConfigurationRepository;
import hr.ht.wifiadmin.soap.WifiPlatformClient;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * Usklađuje bazu s platformom: za zadani broj CPE-ova koji najdulje nisu osvježeni
 * ponovno dohvati konfiguraciju s platforme.
 *
 * <ul>
 *   <li>platforma vrati konfiguraciju → zapis se ažurira (i {@code synced_at})</li>
 *   <li>platforma javi da CPE ne postoji → zapis se briše (platforma je izvor istine)</li>
 *   <li>greška platforme → zapis ostaje kakav je; zbog starog {@code synced_at} bit će među prvima sljedeći put</li>
 * </ul>
 */
@Service
public class WifiSyncService {

    private static final Logger log = LoggerFactory.getLogger(WifiSyncService.class);

    private final WifiPlatformClient platformClient;
    private final WifiConfigurationRepository repository;

    public WifiSyncService(WifiPlatformClient platformClient, WifiConfigurationRepository repository) {
        this.platformClient = platformClient;
        this.repository = repository;
    }

    public SyncResult syncLeastRecentlySynced(int batchSize) {
        List<String> cpeIds = repository.findCpeIdsLeastRecentlySynced(PageRequest.ofSize(batchSize));
        log.info("Sinkronizacija s platformom: {} CPE-ova", cpeIds.size());

        int updated = 0;
        int removed = 0;
        int failed = 0;
        for (String cpeId : cpeIds) {
            try {
                repository.save(WifiConfigurationEntity.from(platformClient.getConfiguration(cpeId), Instant.now()));
                updated++;
            } catch (CpeNotFoundException e) {
                repository.deleteById(cpeId);
                log.info("CPE {} više ne postoji na platformi, obrisan iz baze", cpeId);
                removed++;
            } catch (PlatformException e) {
                log.warn("CPE {} nije sinkroniziran: {}", cpeId, e.getMessage());
                failed++;
            }
        }

        SyncResult result = new SyncResult(updated, removed, failed);
        log.info("Sinkronizacija završena: {}", result);
        return result;
    }
}
