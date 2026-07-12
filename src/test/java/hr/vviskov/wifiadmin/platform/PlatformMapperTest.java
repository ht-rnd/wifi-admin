package hr.vviskov.wifiadmin.platform;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.platform.generated.WifiBandType;
import hr.vviskov.wifiadmin.platform.generated.WifiConfigurationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformMapperTest {

    private final PlatformMapper mapper = new PlatformMapper();

    @Test
    void mapsFullDomainToPlatform() {
        WifiConfiguration domain = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, "secret");

        WifiConfigurationType type = mapper.toPlatform(domain);

        assertThat(type.getCpeId()).isEqualTo("CPE_001");
        assertThat(type.getWifiBand()).isEqualTo(WifiBandType.BAND_5_GHZ);
        assertThat(type.getSsid()).isEqualTo("Office");
        assertThat(type.getEncryptionType())
                .isEqualTo(hr.vviskov.wifiadmin.platform.generated.EncryptionType.WPA_2_PSK);
        assertThat(type.getEncryptionType().value()).isEqualTo("WPA2_PSK");
        assertThat(type.getPassword()).isEqualTo("secret");
    }

    @Test
    void mapsOpenNetworkWithoutPassword() {
        WifiConfiguration domain = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);

        WifiConfigurationType type = mapper.toPlatform(domain);

        assertThat(type.getEncryptionType())
                .isEqualTo(hr.vviskov.wifiadmin.platform.generated.EncryptionType.OPEN);
        assertThat(type.getPassword()).isNull();
    }

    @Test
    void mapsWithoutEncryptionType() {
        WifiConfiguration domain = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", null, null);

        WifiConfigurationType type = mapper.toPlatform(domain);

        assertThat(type.getEncryptionType()).isNull();
        assertThat(type.getPassword()).isNull();
    }

    @Test
    void mapsFullPlatformToDomain() {
        WifiConfigurationType type = new WifiConfigurationType();
        type.setCpeId("CPE_001");
        type.setWifiBand(WifiBandType.BAND_5_GHZ);
        type.setSsid("Office");
        type.setEncryptionType(hr.vviskov.wifiadmin.platform.generated.EncryptionType.WPA_3_SAE);
        type.setPassword("secret");

        WifiConfiguration domain = mapper.toDomain(type);

        assertThat(domain.cpeId()).isEqualTo("CPE_001");
        assertThat(domain.wifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(domain.ssid()).isEqualTo("Office");
        assertThat(domain.encryptionType()).isEqualTo(EncryptionType.WPA3_SAE);
        assertThat(domain.password()).isEqualTo("secret");
    }

    @Test
    void mapsPlatformWithoutEncryptionToDomain() {
        WifiConfigurationType type = new WifiConfigurationType();
        type.setCpeId("CPE_002");
        type.setWifiBand(WifiBandType.BAND_2_4_GHZ);
        type.setSsid("Guest");

        WifiConfiguration domain = mapper.toDomain(type);

        assertThat(domain.encryptionType()).isNull();
        assertThat(domain.password()).isNull();
    }

    @ParameterizedTest
    @EnumSource(EncryptionType.class)
    void roundTripsAllEncryptionTypes(EncryptionType type) {
        WifiConfiguration original = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "SSID", type,
                type == EncryptionType.OPEN ? null : "pw");

        WifiConfiguration roundTripped = mapper.toDomain(mapper.toPlatform(original));

        assertThat(roundTripped).isEqualTo(original);
    }

    @ParameterizedTest
    @EnumSource(WifiBand.class)
    void roundTripsAllWifiBands(WifiBand band) {
        WifiConfiguration original = new WifiConfiguration("CPE_001", band, "SSID", null, null);

        WifiConfiguration roundTripped = mapper.toDomain(mapper.toPlatform(original));

        assertThat(roundTripped.wifiBand()).isEqualTo(band);
    }

}
