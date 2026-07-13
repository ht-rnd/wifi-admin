package hr.vviskov.wifiadmin.db;

import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {

    default List<String> findCpeIds(int limit) {
        return findAll(PageRequest.of(0, limit)).map(WifiConfigurationEntity::getCpeId).toList();
    }
}
