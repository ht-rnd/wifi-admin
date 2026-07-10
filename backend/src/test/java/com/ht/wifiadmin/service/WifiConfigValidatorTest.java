package com.ht.wifiadmin.service;

import com.ht.wifiadmin.inf.exception.InvalidWifiConfigException;
import com.ht.wifiadmin.model.dto.EncryptionType;
import com.ht.wifiadmin.model.dto.WifiBand;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.service.impl.validator.WifiConfigValidator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit test for {@link com.ht.wifiadmin.service.impl.validator.WifiConfigValidator}: covers the business
 * rules — {@code OPEN} carries no password, every other encryption mode requires one, WPA pre-shared keys
 * are 8–63 characters, and encryption defaults to {@code OPEN} when omitted.
 */
class WifiConfigValidatorTest {

    private final WifiConfigValidator validator = new WifiConfigValidator();

    @Test
    void openNetworkWithoutPasswordIsValid() {
        var config = new WifiConfigurationDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);
        assertThatCode(() -> validator.validate(config)).doesNotThrowAnyException();
    }

    @Test
    void missingEncryptionDefaultsToOpenAndPasses() {
        var config = new WifiConfigurationDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", null, null);
        assertThatCode(() -> validator.validate(config)).doesNotThrowAnyException();
    }

    @Test
    void openNetworkWithPasswordIsRejected() {
        var config = new WifiConfigurationDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, "secret12");
        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOfSatisfying(InvalidWifiConfigException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("PASSWORD_NOT_ALLOWED"));
    }

    @Test
    void securedNetworkWithoutPasswordIsRejected() {
        var config = new WifiConfigurationDto("CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, null);
        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOfSatisfying(InvalidWifiConfigException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("PASSWORD_REQUIRED"));
    }

    @Test
    void wpaPreSharedKeyTooShortIsRejected() {
        var config = new WifiConfigurationDto("CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, "short");
        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOfSatisfying(InvalidWifiConfigException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("PASSWORD_LENGTH_INVALID"));
    }

    @Test
    void wpa2EnterpriseWithPasswordIsValid() {
        var config = new WifiConfigurationDto("CPE_001", WifiBand.BAND_5_GHZ, "Corp", EncryptionType.WPA2_ENTERPRISE, "radius-secret");
        assertThatCode(() -> validator.validate(config)).doesNotThrowAnyException();
    }
}
