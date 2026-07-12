package hr.ht.rnd.wifiadmin;

import org.springframework.boot.SpringApplication;

public class TestWifiAdminApplication {

    public static void main(String[] args) {
        SpringApplication.from(WifiAdminApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
