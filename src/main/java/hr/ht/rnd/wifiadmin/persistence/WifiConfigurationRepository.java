package hr.ht.rnd.wifiadmin.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {
}
