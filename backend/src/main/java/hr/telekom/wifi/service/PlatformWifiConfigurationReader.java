package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default reader: fetches configuration directly from the platform. Active
 * unless {@code wifi.read-source=database} is configured.
 */
@Component
@ConditionalOnProperty(name = "wifi.read-source", havingValue = "platform", matchIfMissing = true)
public class PlatformWifiConfigurationReader implements WifiConfigurationReader {

    private final WifiPlatformClient platformClient;

    public PlatformWifiConfigurationReader(WifiPlatformClient platformClient) {
        this.platformClient = platformClient;
    }

    @Override
    public WifiConfiguration read(String cpeId) {
        return platformClient.getConfiguration(cpeId);
    }
}
