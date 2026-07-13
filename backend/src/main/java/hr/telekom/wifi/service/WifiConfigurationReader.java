package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.WifiConfiguration;

/**
 * Strategy for serving WiFi configuration reads. The default implementation
 * reads straight from the platform; the database-backed implementation
 * (enabled via configuration) reads from local storage and treats the platform
 * as the write-through source of truth.
 */
public interface WifiConfigurationReader {

    /** Reads the current configuration for a CPE. */
    WifiConfiguration read(String cpeId);

    /**
     * Callback invoked after a successful platform update so a caching/persisting
     * reader can refresh its copy. No-op for the platform-only reader.
     */
    default void onUpdated(WifiConfiguration configuration) {
    }
}
