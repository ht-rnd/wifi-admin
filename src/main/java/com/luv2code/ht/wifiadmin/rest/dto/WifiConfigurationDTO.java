package com.luv2code.ht.wifiadmin.rest.dto;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.rest.validation.ValidWifiConfiguration;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@ValidWifiConfiguration
public record WifiConfigurationDTO(
        @NotBlank String cpeId,
        @NotNull WifiBand wifiBand,
        @NotBlank String ssid,
        EncryptionType encryptionType,
        String password
) {
}
