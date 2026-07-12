package com.luv2code.ht.wifiadmin.soap;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "wifi-admin.soap")
public class SoapProperties {

    private String endpoint;
    private Actions actions = new Actions();

    @Getter
    @Setter
    public static class Actions {
        private String getCpeId;
        private String updateCpeId;
    }
}