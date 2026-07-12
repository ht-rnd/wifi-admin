package com.luv2code.ht.wifiadmin.rest.mapper;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class WifiConfigurationMapperTest {

    @InjectMocks
    private WifiConfigurationMapper wifiConfigurationMapper;

    @Test
    void shouldMapEntityToDto() {
        WifiConfiguration entity = WifiConfiguration.builder()
                .cpeId("CPE_001")
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("Home-WiFi")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("secretPass123")
                .build();

        WifiConfigurationDTO dto = wifiConfigurationMapper.toDTO(entity);

        assertThat(dto).isNotNull();
        assertThat(dto.cpeId()).isEqualTo("CPE_001");
        assertThat(dto.wifiBand()).isEqualTo(WifiBand.BAND_2_4_GHZ);
        assertThat(dto.ssid()).isEqualTo("Home-WiFi");
        assertThat(dto.encryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(dto.password()).isEqualTo("secretPass123");
    }

    @Test
    void shouldThrowExceptionWhenEntityIsNull() {
        assertThatThrownBy(() -> wifiConfigurationMapper.toDTO(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Entity cannot be null");
    }

    @Test
    void shouldMapDtoToEntity() {
        WifiConfigurationDTO dto = new WifiConfigurationDTO(
                "CPE_002",
                WifiBand.BAND_5_GHZ,
                "Office-WiFi",
                EncryptionType.WPA3_SAE,
                "secureToken789"
        );

        WifiConfiguration entity = wifiConfigurationMapper.toEntity(dto);

        assertThat(entity).isNotNull();
        assertThat(entity.getCpeId()).isEqualTo("CPE_002");
        assertThat(entity.getWifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(entity.getSsid()).isEqualTo("Office-WiFi");
        assertThat(entity.getEncryptionType()).isEqualTo(EncryptionType.WPA3_SAE);
        assertThat(entity.getPassword()).isEqualTo("secureToken789");
    }

    @Test
    void shouldThrowExceptionWhenDtoIsNull() {
        assertThatThrownBy(() -> wifiConfigurationMapper.toEntity(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("DTO cannot be null");
    }
}