package com.ht.wifiadmin.mapping;

import com.ht.wifiadmin.model.dto.WifiBand;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.model.mapper.WifiMapper;
import com.ht.wifiadmin.platform.generated.EncryptionType;
import com.ht.wifiadmin.platform.generated.WifiBandType;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit test for {@link WifiMapper}: verifies the DTO ⇄ generated SOAP model
 * mapping in both directions, including the {@code WPA2_PSK}/{@code WPA_2_PSK} enum bridge that works
 * around {@code xjc}'s digit-splitting of enum constants.
 */
class WifiMapperTest {

    private final WifiMapper mapper = Mappers.getMapper(WifiMapper.class);

    @Test
    void mapsSecuredConfigToPlatform() {
        var dto = new WifiConfigurationDto("CPE_001", WifiBand.BAND_5_GHZ, "Office-5G", com.ht.wifiadmin.model.dto.EncryptionType.WPA2_PSK, "secret-123");

        WifiConfigurationType out = mapper.toPlatform(dto);

        assertThat(out.getCpeId()).isEqualTo("CPE_001");
        assertThat(out.getWifiBand()).isEqualTo(WifiBandType.BAND_5_GHZ);
        assertThat(out.getSsid()).isEqualTo("Office-5G");
        assertThat(out.getEncryptionType()).isEqualTo(EncryptionType.WPA_2_PSK);
        assertThat(out.getPassword()).isEqualTo("secret-123");
    }

    @Test
    void appliesOpenDefaultAndDropsPassword() {
        var dto = new WifiConfigurationDto("CPE_003", WifiBand.BAND_2_4_GHZ, "Guest", null, "should-be-removed");

        WifiConfigurationType out = mapper.toPlatform(dto);

        assertThat(out.getEncryptionType()).isEqualTo(EncryptionType.OPEN);
        assertThat(out.getPassword()).isNull();
    }

    @Test
    void mapsPlatformBackToDto() {
        var src = new WifiConfigurationType();
        src.setCpeId("CPE_002");
        src.setWifiBand(WifiBandType.BAND_5_GHZ);
        src.setSsid("Office-5G");
        src.setEncryptionType(EncryptionType.WPA_2_PSK);
        src.setPassword("seed");

        WifiConfigurationDto dto = mapper.toDto(src);

        assertThat(dto.cpeId()).isEqualTo("CPE_002");
        assertThat(dto.wifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(dto.ssid()).isEqualTo("Office-5G");
        assertThat(dto.encryptionType()).isEqualTo(com.ht.wifiadmin.model.dto.EncryptionType.WPA2_PSK);
        assertThat(dto.password()).isEqualTo("seed");
    }
}
