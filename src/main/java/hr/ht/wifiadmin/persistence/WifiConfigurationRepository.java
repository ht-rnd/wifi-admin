package hr.ht.wifiadmin.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/** Pristup tablici {@code wifi_configuration}; ključ je cpeId. */
public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, String> {
}
