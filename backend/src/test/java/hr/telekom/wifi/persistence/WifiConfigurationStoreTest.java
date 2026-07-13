package hr.telekom.wifi.persistence;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(WifiConfigurationStore.class)
class WifiConfigurationStoreTest {

    @org.springframework.boot.test.context.TestConfiguration
    static class Config {
        @org.springframework.context.annotation.Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    WifiConfigurationStore store;

    @Test
    void savesAndReadsBackConfiguration() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office-5G", EncryptionType.WPA2_PSK, "pw");

        store.save(config);

        assertThat(store.findByCpeId("CPE_001")).contains(config);
    }

    @Test
    void savePersistsOpenNetworkWithNullPassword() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_003", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);

        store.save(config);

        WifiConfiguration loaded = store.findByCpeId("CPE_003").orElseThrow();
        assertThat(loaded.password()).isNull();
        assertThat(loaded.encryptionType()).isEqualTo(EncryptionType.OPEN);
    }

    @Test
    void returnsEmptyForUnknownCpe() {
        assertThat(store.findByCpeId("NOPE")).isEmpty();
    }
}
