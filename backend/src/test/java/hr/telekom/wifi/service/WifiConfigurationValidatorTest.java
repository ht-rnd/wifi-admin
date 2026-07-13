package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WifiConfigurationValidatorTest {

    private final WifiConfigurationValidator validator = new WifiConfigurationValidator();

    @Test
    void acceptsPasswordProtectedNetworkWithPassword() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.WPA2_PSK, "secret");
        assertThatCode(() -> validator.validate(config)).doesNotThrowAnyException();
    }

    @Test
    void rejectsPasswordProtectedNetworkWithoutPassword() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.WPA2_PSK, "  ");
        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessageContaining("requires a password");
    }

    @Test
    void acceptsOpenNetworkWithoutPassword() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);
        assertThatCode(() -> validator.validate(config)).doesNotThrowAnyException();
    }

    @Test
    void rejectsOpenNetworkWithPassword() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, "secret");
        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessageContaining("OPEN");
    }
}
