package com.ht.wifiadmin;

import com.ht.wifiadmin.inf.config.SoapProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.resilience.annotation.EnableResilientMethods;

/**
 * Entry point for the WiFi Admin REST API (a REST-to-SOAP wrapper around the WiFi platform).
 *
 * <p>{@link EnableResilientMethods} activates Spring's native (Boot 4 / Framework 7) declarative resilience,
 * so {@code @Retryable} on the SOAP client retries transient platform failures without any external library.
 */
@SpringBootApplication
@EnableResilientMethods
@EnableConfigurationProperties(SoapProperties.class)
public class WifiAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(WifiAdminApplication.class, args);
    }
}
