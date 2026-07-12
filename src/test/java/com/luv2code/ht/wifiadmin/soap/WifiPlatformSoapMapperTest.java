package com.luv2code.ht.wifiadmin.soap;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import local.wifi_admin.platform.v1.WifiBandType;
import local.wifi_admin.platform.v1.WifiConfigurationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WifiPlatformSoapMapperTest {

    private WifiPlatformSoapMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new WifiPlatformSoapMapper();
    }

    @Test
    void shouldMapDtoToSoapRequest() {
        WifiConfigurationDTO dto = new WifiConfigurationDTO(
                "CPE_001",
                WifiBand.BAND_2_4_GHZ,
                "Test-SSID",
                EncryptionType.WPA2_PSK,
                "SecretPassword"
        );

        UpdateCpeIdRequest request = mapper.toUpdateRequest(dto);

        assertThat(request.getConfiguration()).isNotNull();
        assertThat(request.getConfiguration().getCpeId()).isEqualTo("CPE_001");
        assertThat(request.getConfiguration().getWifiBand()).isEqualTo(WifiBandType.BAND_2_4_GHZ);
        assertThat(request.getConfiguration().getSsid()).isEqualTo("Test-SSID");
        assertThat(request.getConfiguration().getEncryptionType()).isEqualTo(local.wifi_admin.platform.v1.EncryptionType.WPA_2_PSK);
        assertThat(request.getConfiguration().getPassword()).isEqualTo("SecretPassword");
    }

    @Test
    void shouldMapSoapResponseToEntity() {
        WifiConfigurationType soapConfig = new WifiConfigurationType();
        soapConfig.setCpeId("CPE_009");
        soapConfig.setWifiBand(WifiBandType.BAND_5_GHZ);
        soapConfig.setSsid("IoT-Net");
        soapConfig.setEncryptionType(local.wifi_admin.platform.v1.EncryptionType.WPA_3_SAE);
        soapConfig.setPassword("AnotherSecret");

        UpdateCpeIdResponse response = new UpdateCpeIdResponse();
        response.setConfiguration(soapConfig);

        WifiConfiguration entity = mapper.toEntity(response);

        assertThat(entity).isNotNull();
        assertThat(entity.getCpeId()).isEqualTo("CPE_009");
        assertThat(entity.getWifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(entity.getSsid()).isEqualTo("IoT-Net");
        assertThat(entity.getEncryptionType()).isEqualTo(EncryptionType.WPA3_SAE);
        assertThat(entity.getPassword()).isEqualTo("AnotherSecret");
    }
}