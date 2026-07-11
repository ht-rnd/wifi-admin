package hr.vviskov.wifiadmin.db;

import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {

    default Optional<WifiConfiguration> findDomainById(String cpeId) {
        return findById(cpeId).map(WifiConfigurationEntity::toDomain);
    }

    default void saveDomain(WifiConfiguration configuration) {
        save(WifiConfigurationEntity.from(configuration));
    }

    default List<String> findCpeIds(int limit) {
        return findAll(PageRequest.of(0, limit)).map(WifiConfigurationEntity::getCpeId).toList();
    }
}
