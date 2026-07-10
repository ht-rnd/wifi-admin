package com.ht.wifiadmin.inf.aop;

import com.ht.wifiadmin.common.HeaderConsts;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static com.ht.wifiadmin.common.HeaderConsts.CORRELATION_ID;

/**
 * Around-advice that logs entry and exit of every {@code @Controller}/{@code @RestController} method at
 * DEBUG: HTTP method, URI, target controller method, request/response payloads and elapsed time.
 *
 * <p>The correlation id set by {@link com.ht.wifiadmin.inf.web.filter.MDCLoggingFilter} is read from the MDC
 * and a warning is emitted if it changes mid-request (a sign of MDC leaking across threads). Payload logging
 * is DEBUG-only, so it stays off in the {@code prod} profile. Ordered first ({@link Order}) so it wraps the
 * controller invocation as the outermost aspect.
 */
@Aspect
@Component
@Order(1)
@Slf4j
public class RestEndpointLoggingAspect {

    /**
     * Wraps a controller method: logs the incoming request, proceeds, then logs the outcome (response payload
     * and duration) or the error. The original return value or thrown exception is always propagated unchanged.
     *
     * @param joinPoint the intercepted controller invocation
     * @return whatever the controller method returns
     * @throws Throwable rethrows any exception the controller method raises, after logging it
     */
    @Around("@within(org.springframework.web.bind.annotation.RestController) || @within(org.springframework.stereotype.Controller)")
    public Object logRestEndpoint(ProceedingJoinPoint joinPoint) throws Throwable {

        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();

        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        String httpMethod = request.getMethod();
        String uri = request.getRequestURI();
        String correlationId = MDC.get(CORRELATION_ID);

        log.debug(">>> REST ENDPOINT START: {} {} - Controller: {}.{}", httpMethod, uri, className, methodName);
        log.debug("    CorrelationId in MDC: {}", correlationId);

        // Log request JSON
        logRequestDetails(joinPoint);

        long startTime = System.currentTimeMillis();

        try {
            Object result = joinPoint.proceed();

            long duration = System.currentTimeMillis() - startTime;
            String finalCorrelationId = MDC.get(CORRELATION_ID);

            log.debug("<<< REST ENDPOINT END: {} {} - Duration: {}ms", httpMethod, uri, duration);
            log.debug("    Final CorrelationId: {}", finalCorrelationId);

            // Log response JSON
            logResponseDetails(result);

            if (correlationId != null && !correlationId.equals(finalCorrelationId)) {
                log.warn("    CORRELATION ID CHANGED DURING EXECUTION! Start: {}, End: {}", correlationId, finalCorrelationId);
            }

            return result;

        } catch (Throwable ex) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("<<< REST ENDPOINT ERROR: {} {} - Duration: {}ms - Error: {}", httpMethod, uri, duration, ex.getMessage());
            throw ex;
        }
    }

    private void logRequestDetails(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                if (args[i] != null && !isHttpServletRequest(args[i])) {
                    log.debug("    Request JSON: {}", args[i].toString());
                }
            }
        }
    }

    private void logResponseDetails(Object result) {
        if (result != null) {
            log.debug("    Response JSON: {}", result.toString());
        } else {
            log.debug("    Response JSON: null");
        }
    }

    private boolean isHttpServletRequest(Object obj) {
        return obj instanceof HttpServletRequest;
    }
}