package com.luv2code.ht.wifiadmin.entity;

import com.luv2code.ht.wifiadmin.exception.InvalidWifiConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WifiConfigurationTest {

    @Test
    void shouldCreateValidEncryptedConfiguration() {
        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("MyHomeWiFi")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("secret123")
                .build();

        assertThat(config).isNotNull();
        assertThat(config.getCpeId()).isEqualTo("CPE_001");
        assertThat(config.getWifiBand()).isEqualTo(WifiBand.BAND_2_4_GHZ);
        assertThat(config.getSsid()).isEqualTo("MyHomeWiFi");
        assertThat(config.getEncryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(config.getPassword()).isEqualTo("secret123");
    }

    @Test
    void shouldFallbackToOpenWhenEncryptionTypeIsNull() {
        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId("CPE_002")
                .wifiBand(WifiBand.BAND_5_GHZ)
                .ssid("FreeWiFi")
                .encryptionType(null)
                .password(null)
                .build();

        assertThat(config.getEncryptionType()).isEqualTo(EncryptionType.OPEN);
        assertThat(config.getPassword()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldThrowExceptionWhenCpeIdIsInvalid(String invalidCpeId) {
        WifiConfiguration.WifiConfigurationBuilder builder = WifiConfiguration.builder()
                .cpeId(invalidCpeId)
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("SSID")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("pass123");

        assertThatThrownBy(builder::build)
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessage("CPE id must not be empty");
    }

    @Test
    void shouldThrowExceptionWhenWifiBandIsNull() {
        WifiConfiguration.WifiConfigurationBuilder builder = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(null)
                .ssid("SSID")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("pass123");

        assertThatThrownBy(builder::build)
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessage("Wifi band must not be null");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldThrowExceptionWhenSsidIsInvalid(String invalidSsid) {
        WifiConfiguration.WifiConfigurationBuilder builder = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid(invalidSsid)
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("pass123");

        assertThatThrownBy(builder::build)
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessage("SSID must not be empty");
    }

    @Test
    void shouldThrowExceptionWhenPasswordProvidedForOpenNetwork() {
        WifiConfiguration.WifiConfigurationBuilder builder = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("FreeWiFi")
                .encryptionType(EncryptionType.OPEN)
                .password("illegalPassword");

        assertThatThrownBy(builder::build)
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessage("Password must not be provided for OPEN WiFi networks");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldThrowExceptionWhenPasswordMissingForEncryptedNetwork(String invalidPassword) {
        WifiConfiguration.WifiConfigurationBuilder builder = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("SecureWiFi")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password(invalidPassword);

        assertThatThrownBy(builder::build)
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessage("Password is required for encrypted WiFi networks");
    }

    @Test
    void shouldUpdateConfigurationSuccessfully() {
        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("OldSSID")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("oldPassword")
                .build();

        config.updateConfiguration(
                WifiBand.BAND_5_GHZ,
                "NewSSID",
                EncryptionType.WPA3_SAE,
                "newSuperSecretPassword"
        );

        assertThat(config.getWifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(config.getSsid()).isEqualTo("NewSSID");
        assertThat(config.getEncryptionType()).isEqualTo(EncryptionType.WPA3_SAE);
        assertThat(config.getPassword()).isEqualTo("newSuperSecretPassword");
        assertThat(config.getCpeId()).isEqualTo("CPE_001");
    }

    @Test
    void shouldFailUpdateWhenValidationFails() {
        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("InitialSSID")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("initialPass")
                .build();

        assertThatThrownBy(() -> config.updateConfiguration(
                WifiBand.BAND_2_4_GHZ,
                "InitialSSID",
                EncryptionType.WPA2_PSK,
                null
        ))
                .isInstanceOf(InvalidWifiConfigurationException.class)
                .hasMessage("Password is required for encrypted WiFi networks");
    }
}