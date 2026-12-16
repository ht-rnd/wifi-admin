package hr.ht.wifiadmin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class WifiConfigurationValidatorTest {

    private final WifiConfigurationValidator validator = new WifiConfigurationValidator();

    private static WifiConfigurationDto config(EncryptionType encryption, String password) {
        return new WifiConfigurationDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Office", encryption, password);
    }

    @Test
    void missingEncryptionDefaultsToOpen() {
        WifiConfigurationDto result = validator.validateAndNormalize(config(null, null));

        assertThat(result.encryptionType()).isEqualTo(EncryptionType.OPEN);
        assertThat(result.password()).isNull();
    }

    @Test
    void openNetworkDropsPassword() {
        WifiConfigurationDto result = validator.validateAndNormalize(config(EncryptionType.OPEN, "nepotrebna"));

        assertThat(result.password()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = EncryptionType.class, names = {"WPA_PSK", "WPA2_PSK", "WPA3_SAE", "WPA2_ENTERPRISE", "WEP"})
    void passwordRequiredForSecuredNetworks(EncryptionType encryption) {
        assertThatThrownBy(() -> validator.validateAndNormalize(config(encryption, null)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("obavezna");
        assertThatThrownBy(() -> validator.validateAndNormalize(config(encryption, "   ")))
                .isInstanceOf(ValidationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234567", "ovo-je-predugacka-lozinka-koja-ima-vise-od-sezdeset-i-tri-znaka-x"})
    void wpaPassphraseMustBe8To63Characters(String password) {
        assertThatThrownBy(() -> validator.validateAndNormalize(config(EncryptionType.WPA2_PSK, password)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("8 i 63");
    }

    @Test
    void wpaPassphraseMustBePrintableAscii() {
        assertThatThrownBy(() -> validator.validateAndNormalize(config(EncryptionType.WPA2_PSK, "lozinka-čćž")))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("ASCII");
    }

    @Test
    void validWpaConfigurationIsKept() {
        WifiConfigurationDto input = config(EncryptionType.WPA3_SAE, "dobra-lozinka");

        assertThat(validator.validateAndNormalize(input)).isEqualTo(input);
    }

    @Test
    void wepAndEnterpriseOnlyRequireSomePassword() {
        // npr. seed vrijednost CPE_009 iz mocka mora proći bez promjene
        assertThat(validator.validateAndNormalize(config(EncryptionType.WEP, "seed-wifi-09")).password())
                .isEqualTo("seed-wifi-09");
        assertThat(validator.validateAndNormalize(config(EncryptionType.WPA2_ENTERPRISE, "x")).password())
                .isEqualTo("x");
    }
}
