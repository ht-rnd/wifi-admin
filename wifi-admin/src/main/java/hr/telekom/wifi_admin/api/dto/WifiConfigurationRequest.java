package hr.telekom.wifi_admin.api.dto;

import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WifiConfigurationRequest(
        @NotBlank @Size(max = 80) String cpeId,
        @NotNull WifiBand wifiBand,
        @NotBlank @Size(max = 255) String ssid,
        EncryptionType encryptionType,
        @Size(max = 255) String password
) {
}
