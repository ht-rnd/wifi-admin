package com.example.wifiadmin.validator;

import com.example.wifiadmin.dto.EncryptionType;
import com.example.wifiadmin.dto.WifiBand;
import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.exception.WifiValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WifiConfigurationValidatorTest {

    private WifiConfigurationValidator validator;

    @BeforeEach
    void setUp() {
        validator = new WifiConfigurationValidator();
    }

    @Test
    void validate_shouldThrowWhenPasswordMissingForWpa2() {
        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId("CPE_002")
                .wifiBand(WifiBand.BAND_5_GHZ)
                .ssid("Office-5G")
                .encryptionType(EncryptionType.WPA2_PSK)
                .build();

        assertThatThrownBy(() -> validator.validate(config))
                .isInstanceOf(WifiValidationException.class)
                .hasMessageContaining("zahtijeva lozinku");
    }

    @Test
    void validate_shouldAllowOpenWithoutPassword() {
        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId("CPE_003")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("OpenNetwork")
                .encryptionType(EncryptionType.OPEN)
                .build();

        validator.validate(config);
    }
}
