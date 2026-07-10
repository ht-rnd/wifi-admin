package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables scheduling (for the nightly sync) and binds the persistence-related configuration properties.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties({CacheProperties.class, SyncProperties.class, CryptoProperties.class})
public class PersistenceConfig {
}
