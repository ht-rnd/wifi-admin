package hr.telekom.wifi_admin.application.port;

import hr.telekom.wifi_admin.domain.WifiConfiguration;

public interface WifiPlatformPort {

    WifiConfiguration getByCpeId(String cpeId);

    WifiConfiguration update(WifiConfiguration configuration);
}
