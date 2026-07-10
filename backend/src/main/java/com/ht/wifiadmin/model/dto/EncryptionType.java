package com.ht.wifiadmin.model.dto;

/**
 * Wireless encryption mode exposed by the REST API (mirrors {@code EncryptionType} in openapi.yaml).
 */
public enum EncryptionType {

    OPEN,
    WEP,
    WPA_PSK,
    WPA2_PSK,
    WPA3_SAE,
    WPA2_ENTERPRISE;

    /**
     * Whether this mode requires a pre-shared key / password on the REST layer.
     */
    public boolean requiresPassword() {
        return this != OPEN;
    }

    /**
     * Modes whose password is a WPA-style pre-shared key with a length constraint (8..63).
     */
    public boolean isPreSharedKey() {
        return this == WPA_PSK || this == WPA2_PSK || this == WPA3_SAE;
    }
}
