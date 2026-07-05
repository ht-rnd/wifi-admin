package hr.telekom.wifi_admin.application.port;

import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import java.util.Optional;

public interface WifiConfigurationStore {

    Optional<WifiConfiguration> findByCpeId(String cpeId);

    WifiConfiguration save(WifiConfiguration configuration, WifiConfigurationUpdateSource updateSource);
}
