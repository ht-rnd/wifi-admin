package hr.telekom.wifi_admin.infrastructure.persistence;

import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CpeInventoryRepository extends JpaRepository<CpeInventoryEntity, String> {

    Page<CpeInventoryEntity> findByEnabledTrue(Pageable pageable);

    @Query("""
            select inventory
            from CpeInventoryEntity inventory
            where inventory.enabled = true
              and (inventory.nextSyncAt is null or inventory.nextSyncAt <= :now)
            """)
    Page<CpeInventoryEntity> findDue(Instant now, Pageable pageable);
}
