package com.luv2code.ht.wifiadmin.repository;

import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WifiConfigurationRepository extends JpaRepository<WifiConfiguration, UUID> {

    Optional<WifiConfiguration> findByCpeId(String cpeId);

}
