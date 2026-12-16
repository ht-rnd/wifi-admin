package hr.ht.wifiadmin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.exception.ValidationException;
import hr.ht.wifiadmin.persistence.WifiConfigurationEntity;
import hr.ht.wifiadmin.persistence.WifiConfigurationRepository;
import hr.ht.wifiadmin.soap.WifiPlatformClient;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Kada se čita iz baze, kada se ide na platformu i što se sprema. */
class WifiParameterServiceTest {

    private static final WifiConfigurationDto CPE_001 = new WifiConfigurationDto(
            "CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01");

    private final WifiPlatformClient platformClient = mock(WifiPlatformClient.class);
    private final WifiConfigurationRepository repository = mock(WifiConfigurationRepository.class);
    private final WifiParameterService service =
            new WifiParameterService(platformClient, new WifiConfigurationValidator(), repository);

    @Test
    void getReturnsFromDatabaseWithoutCallingPlatform() {
        when(repository.findById("CPE_001"))
                .thenReturn(Optional.of(WifiConfigurationEntity.from(CPE_001, Instant.now())));

        assertThat(service.getWifiParameter("CPE_001")).isEqualTo(CPE_001);
        verifyNoInteractions(platformClient);
    }

    @Test
    void getFetchesFromPlatformAndStoresWhenNotInDatabase() {
        when(repository.findById("CPE_001")).thenReturn(Optional.empty());
        when(platformClient.getConfiguration("CPE_001")).thenReturn(CPE_001);

        assertThat(service.getWifiParameter("CPE_001")).isEqualTo(CPE_001);

        assertThat(savedEntity().toDto()).isEqualTo(CPE_001);
    }

    @Test
    void getUnknownCpeIsNotStored() {
        when(repository.findById("CPE_999")).thenReturn(Optional.empty());
        when(platformClient.getConfiguration("CPE_999")).thenThrow(new CpeNotFoundException("CPE_999"));

        assertThatThrownBy(() -> service.getWifiParameter("CPE_999")).isInstanceOf(CpeNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void updateStoresWhatPlatformConfirmed() {
        WifiConfigurationDto confirmed = new WifiConfigurationDto(
                "CPE_001", WifiBand.BAND_5_GHZ, "Novi", EncryptionType.WPA2_PSK, "nova-lozinka");
        when(platformClient.updateConfiguration(any())).thenReturn(confirmed);

        assertThat(service.updateWifiParameter(confirmed)).isEqualTo(confirmed);

        assertThat(savedEntity().toDto()).isEqualTo(confirmed);
    }

    @Test
    void invalidUpdateTouchesNeitherPlatformNorDatabase() {
        WifiConfigurationDto withoutPassword = new WifiConfigurationDto(
                "CPE_001", WifiBand.BAND_5_GHZ, "Novi", EncryptionType.WPA2_PSK, null);

        assertThatThrownBy(() -> service.updateWifiParameter(withoutPassword))
                .isInstanceOf(ValidationException.class);
        verifyNoInteractions(platformClient, repository);
    }

    @Test
    void failedPlatformUpdateIsNotStored() {
        when(platformClient.updateConfiguration(any())).thenThrow(new PlatformException("timeout"));

        assertThatThrownBy(() -> service.updateWifiParameter(CPE_001)).isInstanceOf(PlatformException.class);
        verify(repository, never()).save(any());
    }

    private WifiConfigurationEntity savedEntity() {
        ArgumentCaptor<WifiConfigurationEntity> captor = ArgumentCaptor.forClass(WifiConfigurationEntity.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }
}
