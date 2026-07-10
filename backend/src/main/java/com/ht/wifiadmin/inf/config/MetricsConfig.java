package com.ht.wifiadmin.inf.config;

import io.micrometer.core.aop.TimedAspect;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Micrometer's {@link TimedAspect} so methods annotated with {@code @Timed} are recorded as timers on
 * the {@link MeterRegistry} and exposed via {@code /actuator/metrics}. Used to time the platform SOAP calls
 * ({@code platform.soap.calls}); HTTP endpoints are already covered by Boot's built-in
 * {@code http.server.requests} metric.
 */
@Configuration
public class MetricsConfig {

    @Bean
    TimedAspect timedAspect(MeterRegistry registry) {
        return new TimedAspect(registry);
    }
}
