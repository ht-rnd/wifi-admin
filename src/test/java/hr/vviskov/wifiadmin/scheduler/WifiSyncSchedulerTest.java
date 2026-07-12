package hr.vviskov.wifiadmin.scheduler;

import hr.vviskov.wifiadmin.config.SyncProperties;
import hr.vviskov.wifiadmin.db.WifiConfigurationStore;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.platform.WifiPlatformAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiSyncSchedulerTest {

    @Mock
    private WifiConfigurationStore store;

    @Mock
    private WifiPlatformAdapter platform;

    @Mock
    private SyncProperties syncProperties;

    @InjectMocks
    private WifiSyncScheduler scheduler;

    @Test
    void syncFetchesAndSavesAllCpes() {
        WifiConfiguration cfg1 = new WifiConfiguration("CPE_001", WifiBand.BAND_2_4_GHZ, "Home", null, null);
        WifiConfiguration cfg2 = new WifiConfiguration("CPE_002", WifiBand.BAND_5_GHZ, "Office", null, null);
        when(syncProperties.batchSize()).thenReturn(10);
        when(store.findCpeIds(10)).thenReturn(List.of("CPE_001", "CPE_002"));
        when(platform.getConfiguration("CPE_001")).thenReturn(cfg1);
        when(platform.getConfiguration("CPE_002")).thenReturn(cfg2);

        scheduler.sync();

        verify(store).save(cfg1);
        verify(store).save(cfg2);
    }

    @Test
    void syncContinuesAfterOneFailure() {
        WifiConfiguration cfg2 = new WifiConfiguration("CPE_002", WifiBand.BAND_5_GHZ, "Office", null, null);
        when(syncProperties.batchSize()).thenReturn(10);
        when(store.findCpeIds(10)).thenReturn(List.of("CPE_001", "CPE_002"));
        when(platform.getConfiguration("CPE_001")).thenThrow(new RuntimeException("timeout"));
        when(platform.getConfiguration("CPE_002")).thenReturn(cfg2);

        scheduler.sync();

        verify(store).save(cfg2);
        verify(store, times(1)).save(any());
    }

    @Test
    void syncDoesNotCallPlatformWhenNoCpesInDb() {
        when(syncProperties.batchSize()).thenReturn(10);
        when(store.findCpeIds(10)).thenReturn(List.of());

        scheduler.sync();

        verifyNoInteractions(platform);
    }

    @Test
    void syncRespectsConfiguredBatchSize() {
        when(syncProperties.batchSize()).thenReturn(5);
        when(store.findCpeIds(5)).thenReturn(List.of());

        scheduler.sync();

        verify(store).findCpeIds(5);
    }
}
