package com.example.wifiadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WifiConfiguration {

    @NotBlank(message = "cpeId je obavezno")
    private String cpeId;

    @NotNull(message = "wifiBand je obavezno")
    private WifiBand wifiBand;

    @NotBlank(message = "ssid je obavezno")
    private String ssid;

    private EncryptionType encryptionType;

    private String password;
}
