package ht.wifiadmin.matteozovic.wifadmin.persistence.repository;

import ht.wifiadmin.matteozovic.wifadmin.persistence.entity.WiFiConfigurationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WiFiConfigurationRepository extends JpaRepository<WiFiConfigurationEntity,String> {
}
