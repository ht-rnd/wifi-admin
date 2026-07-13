package hr.telekom.wifi.scheduler;

import hr.telekom.wifi.config.SyncProperties;
import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.persistence.WifiConfigurationStore;
import hr.telekom.wifi.soap.CpeNotFoundException;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiSyncSchedulerTest {

    @Mock
    WifiPlatformClient platformClient;
    @Mock
    WifiConfigurationStore store;

    private WifiConfiguration config(String id) {
        return new WifiConfiguration(id, WifiBand.BAND_2_4_GHZ, "S", EncryptionType.OPEN, null);
    }

    @Test
    void syncsEachConfiguredCpe() {
        SyncProperties props = new SyncProperties(true, "0 0 2 * * *", 50, List.of("CPE_001", "CPE_002"));
        when(platformClient.getConfiguration("CPE_001")).thenReturn(config("CPE_001"));
        when(platformClient.getConfiguration("CPE_002")).thenReturn(config("CPE_002"));

        new WifiSyncScheduler(props, platformClient, store).sync();

        verify(store, times(2)).save(any());
    }

    @Test
    void respectsBatchSize() {
        SyncProperties props = new SyncProperties(true, "0 0 2 * * *", 1, List.of("CPE_001", "CPE_002"));
        when(platformClient.getConfiguration("CPE_001")).thenReturn(config("CPE_001"));

        new WifiSyncScheduler(props, platformClient, store).sync();

        verify(platformClient, times(1)).getConfiguration(any());
        verify(store, times(1)).save(any());
    }

    @Test
    void continuesWhenACpeIsMissing() {
        SyncProperties props = new SyncProperties(true, "0 0 2 * * *", 50, List.of("CPE_001", "CPE_404"));
        when(platformClient.getConfiguration("CPE_001")).thenReturn(config("CPE_001"));
        when(platformClient.getConfiguration("CPE_404")).thenThrow(new CpeNotFoundException("CPE_404", "not found"));

        new WifiSyncScheduler(props, platformClient, store).sync();

        verify(store, times(1)).save(any());
    }

    @Test
    void skipsWhenNoCpesConfigured() {
        SyncProperties props = new SyncProperties(true, "0 0 2 * * *", 50, List.of());

        new WifiSyncScheduler(props, platformClient, store).sync();

        verify(platformClient, never()).getConfiguration(any());
    }
}
