package hr.telekom.wifi_admin.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {
}
