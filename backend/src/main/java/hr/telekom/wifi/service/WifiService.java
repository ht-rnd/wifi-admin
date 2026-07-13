package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Application service orchestrating WiFi configuration reads and updates.
 *
 * <p>Reads are served through a {@link WifiConfigurationReader} (platform or,
 * when enabled, the local database). Updates always go to the platform — the
 * source of truth — after business validation; the persistence layer is then
 * refreshed as a side effect (see the database-backed reader).
 */
@Service
public class WifiService {

    private static final Logger log = LoggerFactory.getLogger(WifiService.class);

    private final WifiConfigurationReader reader;
    private final WifiPlatformClient platformClient;
    private final WifiConfigurationValidator validator;

    public WifiService(WifiConfigurationReader reader,
                       WifiPlatformClient platformClient,
                       WifiConfigurationValidator validator) {
        this.reader = reader;
        this.platformClient = platformClient;
        this.validator = validator;
    }

    public WifiConfiguration getWifiParameter(String cpeId) {
        log.info("Fetching WiFi configuration for cpeId={}", cpeId);
        return reader.read(cpeId);
    }

    public WifiConfiguration updateWifiParameter(WifiConfiguration configuration) {
        log.info("Updating WiFi configuration for cpeId={}", configuration.cpeId());
        validator.validate(configuration);
        WifiConfiguration confirmed = platformClient.updateConfiguration(configuration);
        reader.onUpdated(confirmed);
        return confirmed;
    }
}
