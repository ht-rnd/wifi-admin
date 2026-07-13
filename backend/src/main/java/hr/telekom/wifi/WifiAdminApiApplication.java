package hr.telekom.wifi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the WiFi Admin API — a REST wrapper around the legacy WiFi
 * platform SOAP service.
 */
@SpringBootApplication
@EnableScheduling
public class WifiAdminApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(WifiAdminApiApplication.class, args);
    }
}
