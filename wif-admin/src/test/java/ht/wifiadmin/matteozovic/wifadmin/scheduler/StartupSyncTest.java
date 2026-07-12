package ht.wifiadmin.matteozovic.wifadmin.scheduler;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.ApplicationArguments;


public class StartupSyncTest {

    private final WiFiScheduler scheduler = Mockito.mock(WiFiScheduler.class);

    @Test
    void runShouldTriggerSchedulerSynchronizationOnApplicationStartup()
            throws Exception {

        StartupSync startupSync = new StartupSync(scheduler);

        ApplicationArguments arguments = Mockito.mock(ApplicationArguments.class);

        startupSync.run(arguments);

        Mockito.verify(scheduler, Mockito.times(1)).syncWiFiConfiguration();
    }
}