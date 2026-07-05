package hr.telekom.wifi_admin.config;

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
import hr.telekom.wifi_admin.application.exception.PlatformCommunicationException;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PlatformResilienceConfig {

    private static final String WIFI_PLATFORM = "wifiPlatform";

    @Bean
    public Retry wifiPlatformRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(250))
                .retryExceptions(PlatformCommunicationException.class)
                .ignoreExceptions(CpeNotFoundException.class)
                .build();
        return Retry.of(WIFI_PLATFORM, config);
    }

    @Bean
    public CircuitBreaker wifiPlatformCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(20)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .recordException(PlatformCommunicationException.class::isInstance)
                .build();
        return CircuitBreaker.of(WIFI_PLATFORM, config);
    }

    @Bean
    public RateLimiter wifiPlatformRateLimiter() {
        RateLimiterConfig config = RateLimiterConfig.custom()
                .limitForPeriod(50)
                .limitRefreshPeriod(Duration.ofSeconds(1))
                .timeoutDuration(Duration.ofSeconds(2))
                .build();
        return RateLimiter.of(WIFI_PLATFORM, config);
    }

    @Bean
    public Bulkhead wifiPlatformBulkhead(WifiSyncProperties syncProperties) {
        BulkheadConfig config = BulkheadConfig.custom()
                .maxConcurrentCalls(syncProperties.concurrency())
                .maxWaitDuration(Duration.ofSeconds(2))
                .build();
        return Bulkhead.of(WIFI_PLATFORM, config);
    }
}
