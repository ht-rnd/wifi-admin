package hr.telekom.wifi.web.dto;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * REST representation of a WiFi configuration, matching the {@code
 * WifiConfiguration} schema in openapi/openapi.yaml.
 *
 * <p>Structural constraints (required fields, enum membership) are enforced by
 * Bean Validation here. The cross-field business rule (password vs. encryption
 * type) is enforced in the service layer so it can raise a domain-specific
 * error.
 */
public record WifiConfigurationDto(

        @Schema(description = "CPE device identifier", example = "CPE_001")
        @NotBlank(message = "cpeId is required")
        String cpeId,

        @Schema(description = "WiFi frequency band", example = "BAND_2_4_GHZ")
        @NotNull(message = "wifiBand is required")
        WifiBand wifiBand,

        @Schema(description = "Wireless network name (SSID)", example = "Office-2G")
        @NotBlank(message = "ssid is required")
        String ssid,

        @Schema(description = "Encryption mode; defaults to OPEN when omitted", example = "WPA2_PSK")
        EncryptionType encryptionType,

        @Schema(description = "Password; required when the encryption mode needs one", example = "s3cret-pass")
        String password
) {
}
