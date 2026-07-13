package hr.telekom.wifi.domain;

/**
 * Business model of a CPE's WiFi configuration. Shared by the service layer,
 * the SOAP client and the persistence layer. {@code encryptionType} is always
 * resolved to a concrete value (defaulting to {@link EncryptionType#OPEN}) by
 * the time a configuration reaches this model.
 */
public record WifiConfiguration(
        String cpeId,
        WifiBand wifiBand,
        String ssid,
        EncryptionType encryptionType,
        String password
) {
}
