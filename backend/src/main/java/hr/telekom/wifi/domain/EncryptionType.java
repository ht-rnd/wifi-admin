package hr.telekom.wifi.domain;

/**
 * Wireless encryption mode. Values mirror the OpenAPI {@code EncryptionType}
 * enum and the WSDL {@code EncryptionType} simple type.
 */
public enum EncryptionType {
    OPEN,
    WEP,
    WPA_PSK,
    WPA2_PSK,
    WPA3_SAE,
    WPA2_ENTERPRISE;

    /**
     * Whether this encryption mode requires a password. {@code OPEN} networks
     * are unauthenticated; every other mode is password-based.
     */
    public boolean requiresPassword() {
        return this != OPEN;
    }
}
