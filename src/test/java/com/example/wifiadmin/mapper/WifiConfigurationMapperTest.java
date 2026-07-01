package com.example.wifiadmin.mapper;

import com.example.wifiadmin.dto.EncryptionType;
import com.example.wifiadmin.dto.WifiBand;
import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.generated.WifiConfigurationType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WifiConfigurationMapperTest {

    private final WifiConfigurationMapper mapper = new WifiConfigurationMapper();

    @Test
    void toDto_shouldMapSoapConfiguration() {
        WifiConfigurationType soapConfig = new WifiConfigurationType();
        soapConfig.setCpeId("CPE_004");
        soapConfig.setWifiBand(com.example.wifiadmin.generated.WifiBandType.BAND_5_GHZ);
        soapConfig.setSsid("Office-5G");
        soapConfig.setEncryptionType(com.example.wifiadmin.generated.EncryptionType.WPA_3_SAE);
        soapConfig.setPassword("secure123");

        WifiConfiguration dto = mapper.toDto(soapConfig);

        assertThat(dto.getCpeId()).isEqualTo("CPE_004");
        assertThat(dto.getWifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(dto.getSsid()).isEqualTo("Office-5G");
        assertThat(dto.getEncryptionType()).isEqualTo(EncryptionType.WPA3_SAE);
        assertThat(dto.getPassword()).isEqualTo("secure123");
    }

    @Test
    void toSoapModel_shouldMapDtoToSoapConfiguration() {
        WifiConfiguration dto = WifiConfiguration.builder()
                .cpeId("CPE_005")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("Office-2G")
                .encryptionType(EncryptionType.OPEN)
                .build();

        WifiConfigurationType soap = mapper.toSoapModel(dto);

        assertThat(soap.getCpeId()).isEqualTo("CPE_005");
        assertThat(soap.getWifiBand()).isEqualTo(com.example.wifiadmin.generated.WifiBandType.BAND_2_4_GHZ);
        assertThat(soap.getSsid()).isEqualTo("Office-2G");
        assertThat(soap.getEncryptionType()).isEqualTo(com.example.wifiadmin.generated.EncryptionType.OPEN);
        assertThat(soap.getPassword()).isNull();
    }
}
