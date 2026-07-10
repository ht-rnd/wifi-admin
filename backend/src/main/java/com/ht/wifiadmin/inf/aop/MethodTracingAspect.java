package com.ht.wifiadmin.inf.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Cross-cutting method tracing for the WiFi platform integration, in two pointcuts:
 * <ul>
 *   <li>{@link #timeSoapCall} — INFO timing of every {@code WifiPlatformSoapClient} call, so platform latency
 *       (and each {@code @Retryable} attempt) is visible independently of the total request time measured by
 *       {@link RestEndpointLoggingAspect}.</li>
 *   <li>{@link #traceServiceCall} — DEBUG trace of the {@code service.impl} layer (args, result, duration);
 *       a no-op unless DEBUG is enabled (the {@code dev} profile).</li>
 * </ul>
 *
 * <p>The two pointcuts advise different join points (SOAP client vs. service methods), so they never compete
 * on ordering. DTO arguments and results mask the password via their {@code toString()}, so nothing sensitive
 * is logged. Self-invocations inside a service are not intercepted — standard Spring proxy behaviour.
 */
@Aspect
@Component
@Order(20)
@Slf4j
public class MethodTracingAspect {

    /**
     * Times every {@code WifiPlatformSoapClient} call, logging the SOAP operation name and how long the
     * platform took to respond (or to fail). Fires once per retry attempt.
     *
     * @param joinPoint the intercepted SOAP client call
     * @return the platform response, unchanged
     * @throws Throwable rethrows whatever the SOAP call raises, after logging the elapsed time
     */
    @Around("execution(* com.ht.wifiadmin.soap.WifiPlatformSoapClient.*(..))")
    public Object timeSoapCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String operation = joinPoint.getSignature().getName();
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            log.info("SOAP {} completed in {}ms", operation, elapsedMs(start));
            return result;
        } catch (Throwable ex) {
            log.warn("SOAP {} failed after {}ms: {}", operation, elapsedMs(start), ex.getMessage());
            throw ex;
        }
    }

    /**
     * Traces a service-layer method call at DEBUG (entry args, exit value + duration, or thrown exception).
     *
     * @param joinPoint the intercepted service method
     * @return the method's result, unchanged
     * @throws Throwable rethrows whatever the method raises, after tracing it
     */
    @Around("execution(* com.ht.wifiadmin.service.impl..*(..))")
    public Object traceServiceCall(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!log.isDebugEnabled()) {
            return joinPoint.proceed();
        }
        String method = joinPoint.getSignature().toShortString();
        long start = System.nanoTime();
        log.debug("→ {} args={}", method, Arrays.toString(joinPoint.getArgs()));
        try {
            Object result = joinPoint.proceed();
            log.debug("← {} returned {} ({}ms)", method, result, elapsedMs(start));
            return result;
        } catch (Throwable ex) {
            log.debug("✗ {} threw {} ({}ms)", method, ex.toString(), elapsedMs(start));
            throw ex;
        }
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
