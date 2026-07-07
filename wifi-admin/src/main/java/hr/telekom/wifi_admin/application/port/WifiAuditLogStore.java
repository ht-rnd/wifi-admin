package hr.telekom.wifi_admin.application.port;

import hr.telekom.wifi_admin.domain.WifiConfiguration;

public interface WifiAuditLogStore {

    void recordSuccessfulUpdate(WifiConfiguration before, WifiConfiguration after, String correlationId);
}
