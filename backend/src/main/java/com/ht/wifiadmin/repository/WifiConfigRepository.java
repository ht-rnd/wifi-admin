package com.ht.wifiadmin.repository;

import com.ht.wifiadmin.model.jpa.WifiConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for the locally cached CPE WiFi configurations. */
public interface WifiConfigRepository extends JpaRepository<WifiConfigEntity, String> {
}
