package ht.wifiadmin.matteozovic.wifadmin.config;


import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;


@Validated
@ConfigurationProperties(prefix = "soap")
public record SoapProperties (
        @NotBlank  String defaultUri,
        Action action) {
    public record Action(
            @NotBlank String getCPE,
            @NotBlank String updateCPE
    ) {
    }
}