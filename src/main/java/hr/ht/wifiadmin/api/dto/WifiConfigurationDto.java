package hr.ht.wifiadmin.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * WiFi konfiguracija CPE uređaja (OpenAPI shema {@code WifiConfiguration}).
 * Isti model koristi se za zahtjev (PUT) i za odgovor (GET i PUT).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WifiConfigurationDto(
        @NotBlank(message = "cpeId je obavezan")
        String cpeId,

        @NotNull(message = "wifiBand je obavezan")
        WifiBand wifiBand,

        @NotBlank(message = "ssid je obavezan")
        @Size(max = 32, message = "ssid smije imati najviše 32 znaka")
        String ssid,

        EncryptionType encryptionType,

        String password) {

    /** Lozinka se nikad ne ispisuje (npr. u logovima). */
    @Override
    public String toString() {
        return "WifiConfigurationDto[cpeId=" + cpeId
                + ", wifiBand=" + wifiBand
                + ", ssid=" + ssid
                + ", encryptionType=" + encryptionType
                + ", password=" + (password == null ? "null" : "****") + "]";
    }
}
