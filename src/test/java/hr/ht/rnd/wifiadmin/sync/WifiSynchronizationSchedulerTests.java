package hr.ht.rnd.wifiadmin.sync;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import hr.ht.rnd.wifiadmin.service.WifiService;
import java.util.List;
import org.junit.jupiter.api.Test;

class WifiSynchronizationSchedulerTests {
    @Test
    void synchronizationHonorsConfiguredCpeLimit() {
        var service = mock(WifiService.class);
        var properties = new WifiSyncProperties(true, false, "0 0 2 * * *", "UTC", 2,
                List.of("CPE_001", "CPE_002", "CPE_003"));
        var scheduler = new WifiSynchronizationScheduler(service, properties);

        scheduler.synchronize();

        verify(service).synchronize("CPE_001");
        verify(service).synchronize("CPE_002");
        verifyNoMoreInteractions(service);
    }
}
