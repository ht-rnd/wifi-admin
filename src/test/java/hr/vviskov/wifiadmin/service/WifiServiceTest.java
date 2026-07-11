package hr.vviskov.wifiadmin.service;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.WifiValidationException;
import hr.vviskov.wifiadmin.platform.WifiPlatformAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiServiceTest {

    @Mock
    private WifiPlatformAdapter platform;

    @InjectMocks
    private WifiService service;

    @Test
    void getConfigurationDelegatesToPlatform() {
        WifiConfiguration expected = new WifiConfiguration("CPE_001", WifiBand.BAND_2_4_GHZ, "Home", null, null);
        when(platform.getConfiguration("CPE_001")).thenReturn(expected);

        WifiConfiguration actual = service.getConfiguration("CPE_001");

        assertThat(actual).isSameAs(expected);
        verify(platform).getConfiguration("CPE_001");
    }

    @Test
    void getConfigurationRejectsBlankCpeId() {
        assertThatThrownBy(() -> service.getConfiguration(" "))
                .isInstanceOf(WifiValidationException.class)
                .extracting("code").isEqualTo("cpeId.blank");
        verifyNoInteractions(platform);
    }

    @Test
    void updateAcceptsOpenNetworkWithoutPassword() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);
        when(platform.updateConfiguration(cfg)).thenReturn(cfg);

        WifiConfiguration result = service.updateConfiguration(cfg);

        assertThat(result).isSameAs(cfg);
        verify(platform).updateConfiguration(cfg);
    }

    @Test
    void updateRejectsOpenNetworkWithPassword() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, "should-not-be-here");

        assertThatThrownBy(() -> service.updateConfiguration(cfg))
                .isInstanceOf(WifiValidationException.class)
                .extracting("code").isEqualTo("password.forbidden");
        verifyNoInteractions(platform);
    }

    @Test
    void updateAcceptsSecuredNetworkWithPassword() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, "secret");
        when(platform.updateConfiguration(cfg)).thenReturn(cfg);

        WifiConfiguration result = service.updateConfiguration(cfg);

        assertThat(result).isSameAs(cfg);
    }

    @Test
    void updateRejectsSecuredNetworkWithoutPassword() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, null);

        assertThatThrownBy(() -> service.updateConfiguration(cfg))
                .isInstanceOf(WifiValidationException.class)
                .extracting("code").isEqualTo("password.required");
        verifyNoInteractions(platform);
    }

    @Test
    void updateRejectsSecuredNetworkWithBlankPassword() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA3_SAE, "   ");

        assertThatThrownBy(() -> service.updateConfiguration(cfg))
                .isInstanceOf(WifiValidationException.class)
                .extracting("code").isEqualTo("password.required");
    }

    @Test
    void updateAcceptsMissingEncryptionType() {
        WifiConfiguration cfg = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Guest", null, null);
        when(platform.updateConfiguration(any())).thenReturn(cfg);

        WifiConfiguration result = service.updateConfiguration(cfg);

        assertThat(result).isSameAs(cfg);
    }

    @Test
    void updateRejectsNullConfiguration() {
        assertThatThrownBy(() -> service.updateConfiguration(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("configuration");
        verifyNoInteractions(platform);
    }

    @Test
    void getConfigurationRejectsNullCpeId() {
        assertThatThrownBy(() -> service.getConfiguration(null))
                .isInstanceOf(WifiValidationException.class)
                .extracting("code").isEqualTo("cpeId.blank");
        verifyNoInteractions(platform);
    }
}
