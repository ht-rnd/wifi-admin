package hr.ht.wifi_admin.dto;

import hr.ht.wifi_admin.enumeration.Encryption;
import hr.ht.wifi_admin.enumeration.WifiBand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record WifiParameterRequest(

    @NotNull(message = "Value cpeId cannot be null")
    String cpeId,
    @NotNull(message = "Value wifiBand cannot be null")
    WifiBand wifiBand,
    @NotNull(message = "Value ssid cannot be null")
    @Pattern(regexp = "^[^!#;+\\]/\"\\t][^+\\]/\"\\t]{0,30}[^ +\\]/\"\\t]$|^[^ !#;+\\]/\"\\t]$",
            message = "Value ssid is not valid")
    String ssid,
    Encryption encryptionType,
    String password
) {
}
