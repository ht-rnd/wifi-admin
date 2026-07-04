package hr.telekom.wifi_admin.domain;

import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;

public record WifiConfiguration(
        String cpeId,
        WifiBand wifiBand,
        String ssid,
        EncryptionType encryptionType,
        String password
) {
}
