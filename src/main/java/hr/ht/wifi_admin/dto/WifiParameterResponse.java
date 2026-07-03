package hr.ht.wifi_admin.dto;

import hr.ht.wifi_admin.enumeration.Encryption;
import hr.ht.wifi_admin.enumeration.WifiBand;

public record WifiParameterResponse(
        String cpeId,
        WifiBand wifiBand,
        String ssid,
        Encryption encryptionType,
        String password
) {
}
