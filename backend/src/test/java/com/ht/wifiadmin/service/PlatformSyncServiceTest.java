package com.ht.wifiadmin.service;

import com.ht.wifiadmin.inf.config.SyncProperties;
import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.service.impl.PlatformSyncService;
import com.ht.wifiadmin.service.impl.WifiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Unit test for {@link com.ht.wifiadmin.service.impl.PlatformSyncService}: verifies the nightly sync
 * refreshes every configured CPE and keeps going when one refresh fails (a single failure is logged, the
 * remaining CPEs are still synced). Collaborators are mocked via Mockito.
 */
@ExtendWith(MockitoExtension.class)
class PlatformSyncServiceTest {

    @Mock
    WifiService wifiService;

    @Test
    void syncsAllConfiguredCpesAndContinuesWhenOneFails() {
        SyncProperties properties = new SyncProperties("0 0 2 * * *", "Europe/Zagreb", "CPE_", 3);
        PlatformSyncService sync = new PlatformSyncService(wifiService, properties);

        // CPE_002 fails — the run must still refresh CPE_001 and CPE_003.
        doReturn(null).when(wifiService).refreshFromPlatform("CPE_001");
        doThrow(new CpeNotFoundException("CPE_002")).when(wifiService).refreshFromPlatform("CPE_002");
        doReturn(null).when(wifiService).refreshFromPlatform("CPE_003");

        sync.syncFromPlatform();

        verify(wifiService).refreshFromPlatform("CPE_001");
        verify(wifiService).refreshFromPlatform("CPE_002");
        verify(wifiService).refreshFromPlatform("CPE_003");
        verifyNoMoreInteractions(wifiService);
    }

    @Test
    void syncsConfiguredCpesOnStartup() {
        SyncProperties properties = new SyncProperties("0 0 2 * * *", "Europe/Zagreb", "CPE_", 2);
        PlatformSyncService sync = new PlatformSyncService(wifiService, properties);

        sync.syncOnStartup();

        verify(wifiService).refreshFromPlatform("CPE_001");
        verify(wifiService).refreshFromPlatform("CPE_002");
        verifyNoMoreInteractions(wifiService);
    }
}
