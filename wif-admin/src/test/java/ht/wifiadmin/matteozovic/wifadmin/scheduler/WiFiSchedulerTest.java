package ht.wifiadmin.matteozovic.wifadmin.scheduler;

import ht.wifiadmin.matteozovic.wifadmin.config.WiFiSyncProperties;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.WiFiBand;
import ht.wifiadmin.matteozovic.wifadmin.service.WiFiConfigurationService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;


public class WiFiSchedulerTest {

    private final WiFiConfigurationService service =
            Mockito.mock(WiFiConfigurationService.class);

    @Test
    void syncWiFiConfigurationShouldNotCallServiceWhenSynchronizationIsDisabled() {
        WiFiSyncProperties properties = new WiFiSyncProperties(
                false,
                List.of("CPE_001", "CPE_002"),
                2
        );

        WiFiScheduler scheduler = new WiFiScheduler(properties, service);

        scheduler.syncWiFiConfiguration();

        Mockito.verify(service, Mockito.never()).getConfigurationFromPlatform("CPE_001");
        Mockito.verify(service, Mockito.never()).getConfigurationFromPlatform("CPE_002");
    }

    @Test
    void syncWiFiConfigurationShouldNotCallServiceWhenCpeIdsAreNull() {
        WiFiSyncProperties properties = new WiFiSyncProperties(
                true,
                null,
                2
        );

        WiFiScheduler scheduler = new WiFiScheduler(properties, service);

        scheduler.syncWiFiConfiguration();

        Mockito.verify(service, Mockito.never()).getConfigurationFromPlatform(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void syncWiFiConfigurationShouldNotCallServiceWhenCpeIdsAreEmpty() {
        WiFiSyncProperties properties = new WiFiSyncProperties(
                true,
                List.of(),
                2
        );

        WiFiScheduler scheduler = new WiFiScheduler(properties, service);

        scheduler.syncWiFiConfiguration();

        Mockito.verify(service,Mockito.never()).getConfigurationFromPlatform(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void syncWiFiConfigurationShouldSynchronizeOnlyConfiguredMaximumNumberOfCpes() {
        WiFiSyncProperties properties = new WiFiSyncProperties(
                true,
                List.of("CPE_001", "CPE_002", "CPE_003", "CPE_004"),
                2
        );

        Mockito.when(service.getConfigurationFromPlatform("CPE_001"))
                .thenReturn(response("CPE_001"));

        Mockito.when(service.getConfigurationFromPlatform("CPE_002"))
                .thenReturn(response("CPE_002"));

        WiFiScheduler scheduler = new WiFiScheduler(properties, service);

        scheduler.syncWiFiConfiguration();

        Mockito.verify(service, Mockito.times(1)).getConfigurationFromPlatform("CPE_001");
        Mockito. verify(service, Mockito.times(1)).getConfigurationFromPlatform("CPE_002");

        Mockito. verify(service, Mockito.never()).getConfigurationFromPlatform("CPE_003");
        Mockito.verify(service, Mockito.never()).getConfigurationFromPlatform("CPE_004");
    }

    @Test
    void syncWiFiConfigurationShouldSynchronizeAllCpesWhenMaxCpeIsGreaterThanListSize() {
        WiFiSyncProperties properties = new WiFiSyncProperties(
                true,
                List.of("CPE_001", "CPE_002"),
                10
        );

        Mockito.when(service.getConfigurationFromPlatform("CPE_001"))
                .thenReturn(response("CPE_001"));

        Mockito.when(service.getConfigurationFromPlatform("CPE_002"))
                .thenReturn(response("CPE_002"));

        WiFiScheduler scheduler = new WiFiScheduler(properties, service);

        scheduler.syncWiFiConfiguration();

        Mockito.verify(service, Mockito.times(1)).getConfigurationFromPlatform("CPE_001");
        Mockito.verify(service,Mockito. times(1)).getConfigurationFromPlatform("CPE_002");
    }

    @Test
    void syncWiFiConfigurationShouldContinueWithNextCpeWhenOneSynchronizationFails() {
        WiFiSyncProperties properties = new WiFiSyncProperties(
                true,
                List.of("CPE_001", "CPE_002", "CPE_003"),
                3
        );

        Mockito.when(service.getConfigurationFromPlatform("CPE_001"))
                .thenReturn(response("CPE_001"));

        Mockito.doThrow(new RuntimeException("SOAP platform error"))
                .when(service)
                .getConfigurationFromPlatform("CPE_002");

        Mockito.when(service.getConfigurationFromPlatform("CPE_003"))
                .thenReturn(response("CPE_003"));

        WiFiScheduler scheduler = new WiFiScheduler(properties, service);

        scheduler.syncWiFiConfiguration();

        Mockito.verify(service, Mockito.times(1)).getConfigurationFromPlatform("CPE_001");
        Mockito.verify(service, Mockito.times(1)).getConfigurationFromPlatform("CPE_002");
        Mockito. verify(service, Mockito.times(1)).getConfigurationFromPlatform("CPE_003");
    }

    private WiFiConfigurationResponse response(String cpeId) {
        return new WiFiConfigurationResponse(
                cpeId,
                WiFiBand.BAND_2_4_GHZ,
                "Office-2G",
                Encryption.WPA2_PSK,
                "seed-wifi-01"
        );
    }
}