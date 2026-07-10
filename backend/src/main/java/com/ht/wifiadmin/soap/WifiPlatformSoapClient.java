package com.ht.wifiadmin.soap;

import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.inf.exception.PlatformException;
import com.ht.wifiadmin.platform.generated.GetCpeIdRequest;
import com.ht.wifiadmin.platform.generated.UpdateCpeIdRequest;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import com.ht.wifiadmin.platform.generated.WifiPlatformPortType;
import io.micrometer.core.annotation.Timed;
import jakarta.xml.ws.WebServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.binding.soap.SoapFault;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

/**
 * Adapter over the generated WiFi platform JAX-WS client. Invokes {@code getCpeID} / {@code updateCpeId}
 * and translates SOAP faults and transport failures into the application's exception vocabulary
 * ({@link CpeNotFoundException}, {@link PlatformException}).
 *
 * <p>Calls are wrapped with Spring's native {@code @Retryable} (Boot 4, {@code org.springframework.resilience},
 * enabled by {@code @EnableResilientMethods}): a transient {@link PlatformException} is retried with
 * exponential backoff, while a {@link CpeNotFoundException} (a definitive 404) is not retried. The retry
 * policy is configured via {@code platform.retry.*} (see {@code application.yml}). Latency is recorded as the
 * {@code platform.soap.calls} Micrometer timer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WifiPlatformSoapClient {

    private final WifiPlatformPortType port;

    /**
     * Invokes the platform's {@code getCpeID} operation.
     *
     * @param cpeId identifier of the CPE to fetch
     * @return the platform's WiFi configuration for the CPE
     * @throws CpeNotFoundException if the platform returns a {@code NotFound} fault for {@code cpeId}
     * @throws PlatformException    on any other SOAP fault or a transport failure (timeout, connection reset)
     */
    @Retryable(includes = PlatformException.class,
            maxRetriesString = "${platform.retry.max-retries:2}",
            delayString = "${platform.retry.delay:200ms}",
            multiplierString = "${platform.retry.multiplier:2.0}",
            maxDelayString = "${platform.retry.max-delay:1s}")
    @Timed(value = "platform.soap.calls", extraTags = {"operation", "getCpeID"}, description = "WiFi platform SOAP call latency")
    public WifiConfigurationType getCpe(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);
        try {
            return port.getCpeID(request).getConfiguration();
        } catch (WebServiceException e) {
            throw translate(e, cpeId, "getCpeID");
        }
    }

    /**
     * Invokes the platform's {@code updateCpeId} operation (replaces the whole WiFi configuration, despite the name).
     *
     * @param configuration the configuration to apply; its {@code cpeId} selects the target CPE
     * @return the configuration as confirmed/echoed by the platform
     * @throws CpeNotFoundException if the platform returns a {@code NotFound} fault for the CPE
     * @throws PlatformException    on any other SOAP fault or a transport failure (timeout, connection reset)
     */
    @Retryable(includes = PlatformException.class,
            maxRetriesString = "${platform.retry.max-retries:2}",
            delayString = "${platform.retry.delay:200ms}",
            multiplierString = "${platform.retry.multiplier:2.0}",
            maxDelayString = "${platform.retry.max-delay:1s}")
    @Timed(value = "platform.soap.calls", extraTags = {"operation", "updateCpeId"}, description = "WiFi platform SOAP call latency")
    public WifiConfigurationType updateCpe(WifiConfigurationType configuration) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        request.setConfiguration(configuration);
        try {
            return port.updateCpeId(request).getConfiguration();
        } catch (WebServiceException e) {
            throw translate(e, configuration.getCpeId(), "updateCpeId");
        }
    }

    /**
     * A SOAP fault carrying a {@code NotFound} code/reason means the CPE is missing (→ 404); any other fault
     * is an upstream platform failure (→ 502); a {@link WebServiceException} with no fault in the chain is a
     * transport failure (→ 502). CXF wraps the fault as a {@code WebServiceException} over a {@link SoapFault}.
     */
    private RuntimeException translate(WebServiceException e, String cpeId, String operation) {
        SoapFault fault = findSoapFault(e);
        if (fault == null) {
            return new PlatformException("Failed to reach the WiFi platform (" + operation + ")", e);
        }
        String code = fault.getFaultCode() != null ? fault.getFaultCode().getLocalPart() : "";
        String reason = fault.getMessage() != null ? fault.getMessage() : "";
        if (code.toLowerCase().contains("notfound") || reason.toLowerCase().contains("not found")) {
            return new CpeNotFoundException(cpeId);
        }
        log.warn("Platform SOAP fault [code={}]: {}", code, reason);
        return new PlatformException("Platform SOAP fault: " + reason, e);
    }

    private SoapFault findSoapFault(Throwable t) {
        for (Throwable cause = t; cause != null; cause = cause.getCause()) {
            if (cause instanceof SoapFault soapFault) {
                return soapFault;
            }
        }
        return null;
    }
}
