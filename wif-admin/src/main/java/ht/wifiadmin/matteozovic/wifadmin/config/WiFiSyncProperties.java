package ht.wifiadmin.matteozovic.wifadmin.config;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;


@Validated
@ConfigurationProperties(prefix = "wifi.sync")
public record WiFiSyncProperties(
        Boolean enabled,
        List<String> cpeIds,
        @Min(1) Integer maxCPE){

}