package hr.vviskov.wifiadmin.web;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.web.generated.model.EncryptionTypeDto;
import hr.vviskov.wifiadmin.web.generated.model.WifiBandDto;
import hr.vviskov.wifiadmin.web.generated.model.WifiConfigurationDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class WifiWebMapperTest {

    private final WifiWebMapper mapper = new WifiWebMapper();

    @Test
    void mapsFullDtoToDomain() {
        WifiConfigurationDto dto = new WifiConfigurationDto("CPE_001", WifiBandDto._5_GHZ, "Office");
        dto.setEncryptionType(EncryptionTypeDto.WPA2_PSK);
        dto.setPassword("secret");

        WifiConfiguration domain = mapper.toDomain(dto);

        assertThat(domain.cpeId()).isEqualTo("CPE_001");
        assertThat(domain.wifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(domain.ssid()).isEqualTo("Office");
        assertThat(domain.encryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(domain.password()).isEqualTo("secret");
    }

    @Test
    void mapsDtoWithoutEncryptionToDomain() {
        WifiConfigurationDto dto = new WifiConfigurationDto("CPE_001", WifiBandDto._2_4_GHZ, "Guest");

        WifiConfiguration domain = mapper.toDomain(dto);

        assertThat(domain.encryptionType()).isNull();
        assertThat(domain.password()).isNull();
    }

    @Test
    void mapsFullDomainToDto() {
        WifiConfiguration domain = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA3_SAE, "secret");

        WifiConfigurationDto dto = mapper.toDto(domain);

        assertThat(dto.getCpeId()).isEqualTo("CPE_001");
        assertThat(dto.getWifiBand()).isEqualTo(WifiBandDto._5_GHZ);
        assertThat(dto.getSsid()).isEqualTo("Office");
        assertThat(dto.getEncryptionType()).isEqualTo(EncryptionTypeDto.WPA3_SAE);
        assertThat(dto.getPassword()).isEqualTo("secret");
    }

    @Test
    void mapsDomainWithoutEncryptionToDto() {
        WifiConfiguration domain = new WifiConfiguration("CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", null, null);

        WifiConfigurationDto dto = mapper.toDto(domain);

        assertThat(dto.getEncryptionType()).isNull();
        assertThat(dto.getPassword()).isNull();
    }

    @ParameterizedTest
    @EnumSource(EncryptionType.class)
    void roundTripsAllEncryptionTypes(EncryptionType type) {
        WifiConfiguration original = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "SSID", type,
                type == EncryptionType.OPEN ? null : "pw");

        WifiConfiguration roundTripped = mapper.toDomain(mapper.toDto(original));

        assertThat(roundTripped).isEqualTo(original);
    }

    @ParameterizedTest
    @EnumSource(WifiBand.class)
    void roundTripsAllWifiBands(WifiBand band) {
        WifiConfiguration original = new WifiConfiguration("CPE_001", band, "SSID", null, null);

        WifiConfiguration roundTripped = mapper.toDomain(mapper.toDto(original));

        assertThat(roundTripped.wifiBand()).isEqualTo(band);
    }
}
