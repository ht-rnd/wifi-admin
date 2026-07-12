package ht.wifiadmin.matteozovic.wifadmin.config;


import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;


@Validated
@ConfigurationProperties(prefix = "wifi.sync")
public record WiFiSyncProperties(
        Boolean enabled,
        List<String> cpeIds,
        @Min(1) Integer maxCpe){

}