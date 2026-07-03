package hr.ht.wifi_admin.repository;

import hr.ht.wifi_admin.entity.WifiConfigurationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WifiConfigurationRepository extends JpaRepository<WifiConfigurationEntity, UUID> {

    Optional<WifiConfigurationEntity> findByCpeId(String cpeId);
}