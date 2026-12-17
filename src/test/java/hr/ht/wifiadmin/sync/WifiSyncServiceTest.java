package hr.ht.wifiadmin.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.persistence.WifiConfigurationEntity;
import hr.ht.wifiadmin.persistence.WifiConfigurationRepository;
import hr.ht.wifiadmin.soap.WifiPlatformClient;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;

class WifiSyncServiceTest {

    private final WifiPlatformClient platformClient = mock(WifiPlatformClient.class);
    private final WifiConfigurationRepository repository = mock(WifiConfigurationRepository.class);
    private final WifiSyncService syncService = new WifiSyncService(platformClient, repository);

    private static WifiConfigurationDto config(String cpeId, String ssid) {
        return new WifiConfigurationDto(cpeId, WifiBand.BAND_5_GHZ, ssid, EncryptionType.WPA2_PSK, "lozinka-123");
    }

    @Test
    void asksRepositoryForConfiguredNumberOfCpes() {
        when(repository.findCpeIdsLeastRecentlySynced(any())).thenReturn(List.of());

        syncService.syncLeastRecentlySynced(25);

        verify(repository).findCpeIdsLeastRecentlySynced(PageRequest.ofSize(25));
    }

    @Test
    void updatesRecordsWithFreshDataFromPlatform() {
        when(repository.findCpeIdsLeastRecentlySynced(any())).thenReturn(List.of("CPE_001"));
        when(platformClient.getConfiguration("CPE_001")).thenReturn(config("CPE_001", "Novo-s-platforme"));

        SyncResult result = syncService.syncLeastRecentlySynced(10);

        assertThat(result).isEqualTo(new SyncResult(1, 0, 0));
        ArgumentCaptor<WifiConfigurationEntity> saved = ArgumentCaptor.forClass(WifiConfigurationEntity.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().toDto().ssid()).isEqualTo("Novo-s-platforme");
    }

    @Test
    void deletesCpeThatNoLongerExistsOnPlatform() {
        when(repository.findCpeIdsLeastRecentlySynced(any())).thenReturn(List.of("CPE_GONE"));
        when(platformClient.getConfiguration("CPE_GONE")).thenThrow(new CpeNotFoundException("CPE_GONE"));

        SyncResult result = syncService.syncLeastRecentlySynced(10);

        assertThat(result).isEqualTo(new SyncResult(0, 1, 0));
        verify(repository).deleteById("CPE_GONE");
        verify(repository, never()).save(any());
    }

    @Test
    void platformErrorLeavesRecordAndContinuesWithOthers() {
        when(repository.findCpeIdsLeastRecentlySynced(any())).thenReturn(List.of("CPE_001", "CPE_002"));
        when(platformClient.getConfiguration("CPE_001")).thenThrow(new PlatformException("timeout"));
        when(platformClient.getConfiguration("CPE_002")).thenReturn(config("CPE_002", "Office-5G"));

        SyncResult result = syncService.syncLeastRecentlySynced(10);

        assertThat(result).isEqualTo(new SyncResult(1, 0, 1));
        verify(repository, never()).deleteById(any());
        verify(repository).save(any());
    }
}
