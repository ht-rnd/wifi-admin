package hr.ht.wifi_admin.service;

import hr.ht.wifi_admin.repository.WifiConfigurationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InitialSyncRunner implements ApplicationRunner {

    private final WifiConfigurationRepository repository;

    private final WifiConfigurationService wifiConfigurationService;

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() == 0) {
            wifiConfigurationService.sync();
        }
    }
}