package hr.vviskov.wifiadmin.domain;

public record WifiConfiguration(
        String cpeId,
        WifiBand wifiBand,
        String ssid,
        EncryptionType encryptionType,
        String password
) {
    public WifiConfiguration {
        if (cpeId == null || cpeId.isBlank()) {
            throw new IllegalArgumentException("cpeId must not be blank");
        }
        if (wifiBand == null) {
            throw new IllegalArgumentException("wifiBand must not be null");
        }
        if (ssid == null || ssid.isBlank()) {
            throw new IllegalArgumentException("ssid must not be blank");
        }
    }

    @Override
    public String toString() {
        return "WifiConfiguration[cpeId=%s, wifiBand=%s, ssid=%s, encryptionType=%s, password=%s]"
                .formatted(cpeId, wifiBand, ssid, encryptionType, mask(password));
    }

    private static String mask(String value) {
        if (value == null) {
            return "null";
        }
        return "***";
    }
}
