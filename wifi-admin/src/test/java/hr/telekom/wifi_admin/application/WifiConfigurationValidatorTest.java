package hr.telekom.wifi_admin.application;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import hr.telekom.wifi_admin.application.exception.WifiValidationException;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import org.junit.jupiter.api.Test;

class WifiConfigurationValidatorTest {

    private final WifiConfigurationValidator validator = new WifiConfigurationValidator();

    @Test
    void acceptsOpenNetworkWithoutPassword() {
        WifiConfiguration configuration = new WifiConfiguration(
                "CPE_001",
                WifiBand.BAND_2_4_GHZ,
                "Guest",
                EncryptionType.OPEN,
                null
        );

        assertThatCode(() -> validator.validate(configuration)).doesNotThrowAnyException();
    }

    @Test
    void rejectsSecureNetworkWithoutPassword() {
        WifiConfiguration configuration = new WifiConfiguration(
                "CPE_001",
                WifiBand.BAND_5_GHZ,
                "Private",
                EncryptionType.WPA2_PSK,
                " "
        );

        assertThatThrownBy(() -> validator.validate(configuration))
                .isInstanceOf(WifiValidationException.class)
                .hasMessageContaining("Password is required");
    }
}
