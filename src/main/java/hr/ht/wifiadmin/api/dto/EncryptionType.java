package hr.ht.wifiadmin.api.dto;

/** Način šifriranja bežične mreže (OpenAPI shema {@code EncryptionType}). */
public enum EncryptionType {
    OPEN,
    WEP,
    WPA_PSK,
    WPA2_PSK,
    WPA3_SAE,
    WPA2_ENTERPRISE
}
