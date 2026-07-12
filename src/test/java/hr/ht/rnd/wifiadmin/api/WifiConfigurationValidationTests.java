package hr.ht.rnd.wifiadmin.api;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class WifiConfigurationValidationTests {
    private final jakarta.validation.Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void encryptedNetworkRequiresPassword() {
        var configuration = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.WPA2_PSK, null);

        assertThat(validator.validate(configuration))
                .extracting(ConstraintViolation::getMessage)
                .contains("password is required for encrypted networks and must be absent for OPEN networks");
    }

    @Test
    void omittedEncryptionDefaultsToOpen() {
        var configuration = new WifiConfiguration("CPE_001", WifiBand.BAND_5_GHZ, "Guest", null, null);

        assertThat(validator.validate(configuration)).isEmpty();
        assertThat(configuration.effectiveEncryptionType()).isEqualTo(EncryptionType.OPEN);
    }
}
