package hr.vviskov.wifiadmin.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WifiConfigurationTest {

    @Test
    void constructsWithMinimalRequiredFields() {
        WifiConfiguration cfg = new WifiConfiguration("CPE_001", WifiBand.BAND_2_4_GHZ, "Home", null, null);

        assertThat(cfg.cpeId()).isEqualTo("CPE_001");
        assertThat(cfg.wifiBand()).isEqualTo(WifiBand.BAND_2_4_GHZ);
        assertThat(cfg.encryptionType()).isNull();
        assertThat(cfg.password()).isNull();
    }

    @Test
    void rejectsBlankCpeId() {
        assertThatThrownBy(() -> new WifiConfiguration(" ", WifiBand.BAND_5_GHZ, "Home", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cpeId");
    }

    @Test
    void rejectsNullWifiBand() {
        assertThatThrownBy(() -> new WifiConfiguration("CPE_001", null, "Home", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("wifiBand");
    }

    @Test
    void rejectsBlankSsid() {
        assertThatThrownBy(() -> new WifiConfiguration("CPE_001", WifiBand.BAND_2_4_GHZ, "", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ssid");
    }

    @Test
    void toStringMasksPassword() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, "top-secret");

        String str = cfg.toString();

        assertThat(str)
                .doesNotContain("top-secret")
                .contains("password=***")
                .contains("cpeId=CPE_001")
                .contains("ssid=Office");
    }

    @Test
    void toStringShowsNullPasswordExplicitly() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);

        assertThat(cfg.toString()).contains("password=null");
    }
}
