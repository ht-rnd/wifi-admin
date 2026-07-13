package hr.telekom.wifi.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository for cached WiFi configurations, keyed by {@code cpeId}.
 */
public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {
}
