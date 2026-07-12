package com.luv2code.ht.wifiadmin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class WifiAdminApplication {

    static void main(String[] args) {
        SpringApplication.run(WifiAdminApplication.class, args);
    }

}
