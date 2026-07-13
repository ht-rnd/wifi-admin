package hr.vviskov.wifiadmin.config;

import hr.vviskov.wifiadmin.db.WifiConfigurationStore;
import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Profile("local")
@Component
@RequiredArgsConstructor
public class LocalDataSeeder implements ApplicationRunner {

    private final WifiConfigurationStore store;

    @Override
    public void run(ApplicationArguments args) {
        save("CPE_001", WifiBand.BAND_2_4_GHZ, "HomeNetwork",   EncryptionType.WPA2_PSK, "secret123");
        save("CPE_002", WifiBand.BAND_5_GHZ,   "OfficeWifi",    EncryptionType.WPA3_SAE, "officepass");
        save("CPE_004", WifiBand.BAND_5_GHZ,   "IoTDevices",    EncryptionType.WPA2_PSK, "iotpass456");
        save("CPE_005", WifiBand.BAND_2_4_GHZ, "BackupNetwork", EncryptionType.WPA_PSK,  "backupkey");
        log.info("Local seed passwords encrypted and saved");
    }

    private void save(String cpeId, WifiBand band, String ssid, EncryptionType encryption, String password) {
        store.save(new WifiConfiguration(cpeId, band, ssid, encryption, password));
    }
}
