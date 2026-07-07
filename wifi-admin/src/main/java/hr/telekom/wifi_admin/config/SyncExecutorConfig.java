package hr.telekom.wifi_admin.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class SyncExecutorConfig {

    @Bean
    public Executor wifiSyncExecutor(WifiSyncProperties syncProperties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("wifi-sync-");
        executor.setCorePoolSize(syncProperties.concurrency());
        executor.setMaxPoolSize(syncProperties.concurrency());
        executor.setQueueCapacity(syncProperties.pageSize());
        executor.initialize();
        return executor;
    }

    @Bean
    public Executor wifiSyncJobExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("wifi-sync-job-");
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(10);
        executor.initialize();
        return executor;
    }
}
