package ht.wifiadmin.matteozovic.wifadmin.scheduler;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupSync implements ApplicationRunner {

    private final WiFiScheduler wiFiScheduler;

    public StartupSync(WiFiScheduler wiFiScheduler) {
        this.wiFiScheduler = wiFiScheduler;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        wiFiScheduler.syncWiFiConfiguration();
    }
}
