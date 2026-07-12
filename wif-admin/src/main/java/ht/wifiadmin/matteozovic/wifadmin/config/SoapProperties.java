package ht.wifiadmin.matteozovic.wifadmin.config;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;


@Validated
@ConfigurationProperties(prefix = "soap")
public record SoapProperties (
        @NotBlank  String defaultUri,
        @Validated @NotNull Action action) {
    public record Action(
            @NotBlank String getCpe,
            @NotBlank String updateCpe
    ) {
    }
}