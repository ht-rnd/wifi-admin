package hr.ht.wifiadmin.persistence;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Pristup tablici {@code wifi_configuration}; ključ je cpeId. */
public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {

    /** cpeId-jevi zapisa koji najdulje nisu usklađeni s platformom (za noćnu sinkronizaciju). */
    @Query("SELECT e.cpeId FROM WifiConfigurationEntity e ORDER BY e.syncedAt ASC")
    List<String> findCpeIdsLeastRecentlySynced(Pageable limit);
}
