package com.ht.wifiadmin.model.dto;

import com.ht.wifiadmin.service.impl.validator.WifiConfigValidator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * REST representation of a CPE WiFi configuration ({@code WifiConfiguration} in openapi.yaml).
 *
 * <p>Structural constraints (required fields, sizes) are enforced here with Bean Validation.
 * Cross-field business rules (password vs. encryption type) live in
 * {@link WifiConfigValidator} so they can carry precise error codes.</p>
 */
public record WifiConfigurationDto(

        @NotBlank
        @Size(max = 64)
        String cpeId,

        @NotNull
        WifiBand wifiBand,

        @NotBlank
        @Size(max = 32)
        String ssid,

        EncryptionType encryptionType,

        @Size(max = 63)
        String password
) {
    /**
     * Encryption actually applied: OPEN is assumed when the client omits the field (per the OpenAPI contract).
     */
    public EncryptionType effectiveEncryptionType() {
        return encryptionType != null ? encryptionType : EncryptionType.OPEN;
    }

    /**
     * Masks {@code password} so it never leaks into logs, stack traces or the request/response logging aspect.
     * Keeps {@code null} vs {@code ***} so presence/absence is still visible when debugging.
     */
    @Override
    public String toString() {
        return "WifiConfigurationDto[cpeId=" + cpeId
                + ", wifiBand=" + wifiBand
                + ", ssid=" + ssid
                + ", encryptionType=" + encryptionType
                + ", password=" + (password == null ? "null" : "***")
                + "]";
    }
}
