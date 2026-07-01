package com.example.wifiadmin.service;

import com.example.wifiadmin.client.WifiPlatformSoapClient;
import com.example.wifiadmin.dto.EncryptionType;
import com.example.wifiadmin.dto.WifiBand;
import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.generated.WifiConfigurationType;
import com.example.wifiadmin.mapper.WifiConfigurationMapper;
import com.example.wifiadmin.validator.WifiConfigurationValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiAdminServiceTest {

    @Mock
    private WifiPlatformSoapClient soapClient;

    @Mock
    private WifiConfigurationMapper configurationMapper;

    @Mock
    private WifiConfigurationValidator validator;

    @InjectMocks
    private WifiAdminService wifiAdminService;

    private WifiConfiguration dtoConfig;
    private WifiConfigurationType soapConfig;

    @BeforeEach
    void setUp() {
        dtoConfig = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("Office-2G")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("pass1234")
                .build();

        soapConfig = new WifiConfigurationType();
        soapConfig.setCpeId("CPE_001");
        soapConfig.setWifiBand(com.example.wifiadmin.generated.WifiBandType.BAND_2_4_GHZ);
        soapConfig.setSsid("Office-2G");
        soapConfig.setEncryptionType(com.example.wifiadmin.generated.EncryptionType.WPA_2_PSK);
        soapConfig.setPassword("pass1234");
    }

    @Test
    void getWifiConfiguration_shouldReturnMappedDto() {
        when(soapClient.getCpeConfiguration("CPE_001")).thenReturn(soapConfig);
        when(configurationMapper.toDto(soapConfig)).thenReturn(dtoConfig);

        WifiConfiguration result = wifiAdminService.getWifiConfiguration("CPE_001");

        assertThat(result).isEqualTo(dtoConfig);
    }

    @Test
    void updateWifiConfiguration_shouldValidateAndReturnUpdatedDto() {
        when(configurationMapper.toSoapModel(dtoConfig)).thenReturn(soapConfig);
        when(soapClient.updateCpeConfiguration(soapConfig)).thenReturn(soapConfig);
        when(configurationMapper.toDto(soapConfig)).thenReturn(dtoConfig);

        WifiConfiguration result = wifiAdminService.updateWifiConfiguration(dtoConfig);

        assertThat(result).isEqualTo(dtoConfig);
    }
}
