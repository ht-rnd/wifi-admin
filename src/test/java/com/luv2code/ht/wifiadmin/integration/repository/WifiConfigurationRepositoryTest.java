package com.luv2code.ht.wifiadmin.integration.repository;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.integration.RepositoryTest;
import com.luv2code.ht.wifiadmin.repository.WifiConfigurationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@RepositoryTest
class WifiConfigurationRepositoryTest {

    @Autowired
    private WifiConfigurationRepository wifiConfigurationRepository;

    @Test
    void shouldFindWifiConfigurationByCpeId() {
        String targetCpeId = "CPE_001";

        Optional<WifiConfiguration> foundConfigOpt = wifiConfigurationRepository.findByCpeId(targetCpeId);

        assertThat(foundConfigOpt).isPresent();

        WifiConfiguration foundConfig = foundConfigOpt.get();
        assertThat(foundConfig.getCpeId()).isEqualTo(targetCpeId);
        assertThat(foundConfig.getSsid()).isEqualTo("MojTelekom-2G-Home");
        assertThat(foundConfig.getWifiBand()).isEqualTo(WifiBand.BAND_2_4_GHZ);
        assertThat(foundConfig.getEncryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(foundConfig.getPassword()).isEqualTo("sigurnaLozinka123");
    }

    @Test
    void shouldReturnEmptyOptionalWhenCpeIdDoesNotExist() {
        Optional<WifiConfiguration> foundConfigOpt = wifiConfigurationRepository.findByCpeId("NON_EXISTING_CPE_999");

        assertThat(foundConfigOpt).isEmpty();
    }
}
