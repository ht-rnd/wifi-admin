package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.persistence.WifiConfigurationStore;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Database-backed reader: serves GET requests from the local cache. Active when
 * {@code wifi.read-source=database}.
 *
 * <p>On a cache miss the configuration is fetched from the platform once,
 * persisted, and returned (lazy population). Successful updates are written
 * through so the cache stays consistent.
 */
@Component
@ConditionalOnProperty(name = "wifi.read-source", havingValue = "database")
public class DatabaseWifiConfigurationReader implements WifiConfigurationReader {

    private static final Logger log = LoggerFactory.getLogger(DatabaseWifiConfigurationReader.class);

    private final WifiConfigurationStore store;
    private final WifiPlatformClient platformClient;

    public DatabaseWifiConfigurationReader(WifiConfigurationStore store, WifiPlatformClient platformClient) {
        this.store = store;
        this.platformClient = platformClient;
    }

    @Override
    public WifiConfiguration read(String cpeId) {
        return store.findByCpeId(cpeId).orElseGet(() -> {
            log.info("Cache miss for cpeId={}, fetching from platform", cpeId);
            WifiConfiguration fromPlatform = platformClient.getConfiguration(cpeId);
            return store.save(fromPlatform);
        });
    }

    @Override
    public void onUpdated(WifiConfiguration configuration) {
        store.save(configuration);
    }
}
