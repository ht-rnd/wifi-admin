package hr.telekom.wifi_admin.infrastructure.soap;

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
import hr.telekom.wifi_admin.application.exception.PlatformCommunicationException;
import hr.telekom.wifi_admin.config.WifiPlatformProperties;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.infrastructure.soap.generated.GetCpeIdRequest;
import hr.telekom.wifi_admin.infrastructure.soap.generated.GetCpeIdResponse;
import hr.telekom.wifi_admin.infrastructure.soap.generated.UpdateCpeIdRequest;
import hr.telekom.wifi_admin.infrastructure.soap.generated.UpdateCpeIdResponse;
import hr.telekom.wifi_admin.mapper.WifiSoapMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.retry.Retry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.xml.bind.JAXBElement;
import java.io.IOException;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.oxm.UnmarshallingFailureException;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.WebServiceTransportException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;
import org.springframework.ws.soap.client.core.SoapActionCallback;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.WebServiceMessage;

@Component
public class SpringWsWifiPlatformClient implements WifiPlatformClient {

    private static final String SOAP_ACTION_GET = "http://wifi-admin.local/platform/v1#getCpeID";
    private static final String SOAP_ACTION_UPDATE = "http://wifi-admin.local/platform/v1#updateCpeId";

    private final WebServiceTemplate webServiceTemplate;
    private final WifiPlatformProperties properties;
    private final WifiSoapMapper mapper;
    private final Retry retry;
    private final CircuitBreaker circuitBreaker;
    private final RateLimiter rateLimiter;
    private final Bulkhead bulkhead;
    private final Counter soapCallCounter;
    private final Counter soapFailureCounter;

    public SpringWsWifiPlatformClient(
            WebServiceTemplate webServiceTemplate,
            WifiPlatformProperties properties,
            WifiSoapMapper mapper,
            Retry wifiPlatformRetry,
            CircuitBreaker wifiPlatformCircuitBreaker,
            RateLimiter wifiPlatformRateLimiter,
            Bulkhead wifiPlatformBulkhead,
            MeterRegistry meterRegistry
    ) {
        this.webServiceTemplate = webServiceTemplate;
        this.properties = properties;
        this.mapper = mapper;
        this.retry = wifiPlatformRetry;
        this.circuitBreaker = wifiPlatformCircuitBreaker;
        this.rateLimiter = wifiPlatformRateLimiter;
        this.bulkhead = wifiPlatformBulkhead;
        this.soapCallCounter = Counter.builder("wifi.soap.calls").register(meterRegistry);
        this.soapFailureCounter = Counter.builder("wifi.soap.failures").register(meterRegistry);
    }

    @Override
    public WifiConfiguration getByCpeId(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);

        GetCpeIdResponse response = send(request, SOAP_ACTION_GET, GetCpeIdResponse.class);
        return mapper.toDomain(response.getConfiguration());
    }

    @Override
    public WifiConfiguration update(WifiConfiguration configuration) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        request.setConfiguration(mapper.toSoap(configuration));

        UpdateCpeIdResponse response = send(request, SOAP_ACTION_UPDATE, UpdateCpeIdResponse.class);
        return mapper.toDomain(response.getConfiguration());
    }

    private <T> T send(Object request, String soapAction, Class<T> responseType) {
        Supplier<T> soapCall = () -> doSend(request, soapAction, responseType);
        Supplier<T> protectedCall = RateLimiter.decorateSupplier(
                rateLimiter,
                Bulkhead.decorateSupplier(
                        bulkhead,
                        CircuitBreaker.decorateSupplier(
                                circuitBreaker,
                                Retry.decorateSupplier(retry, soapCall)
                        )
                )
        );
        return protectedCall.get();
    }

    private <T> T doSend(Object request, String soapAction, Class<T> responseType) {
        soapCallCounter.increment();
        try {
            Object response = webServiceTemplate.marshalSendAndReceive(
                    properties.url(),
                    request,
                    new PrefixAwareSoapActionCallback(soapAction)
            );
            return responseType.cast(unwrap(response));
        } catch (SoapFaultClientException exception) {
            soapFailureCounter.increment();
            throw mapSoapFault(exception);
        } catch (WebServiceTransportException exception) {
            soapFailureCounter.increment();
            throw new PlatformCommunicationException("Unable to communicate with SOAP platform", exception);
        } catch (UnmarshallingFailureException exception) {
            soapFailureCounter.increment();
            throw mapUnmarshallingFailure(exception);
        } catch (SoapMessageCreationException exception) {
            soapFailureCounter.increment();
            throw new PlatformCommunicationException("Unable to parse SOAP response", exception);
        } catch (WebServiceClientException exception) {
            soapFailureCounter.increment();
            throw new PlatformCommunicationException("SOAP platform call failed", exception);
        } catch (ClassCastException exception) {
            soapFailureCounter.increment();
            throw new PlatformCommunicationException("Unexpected SOAP response type", exception);
        }
    }

    private Object unwrap(Object response) {
        return response instanceof JAXBElement<?> element ? element.getValue() : response;
    }

    private RuntimeException mapSoapFault(SoapFaultClientException exception) {
        String fault = exception.getFaultStringOrReason();
        if (fault != null && fault.toLowerCase().contains("not found")) {
            return new CpeNotFoundException(fault);
        }
        return new PlatformCommunicationException("SOAP platform returned fault: " + fault);
    }

    private RuntimeException mapUnmarshallingFailure(UnmarshallingFailureException exception) {
        String message = exception.getMostSpecificCause().getMessage();
        if (message != null && message.contains("Fault")) {
            return new CpeNotFoundException("CPE not found");
        }
        return new PlatformCommunicationException("Unable to parse SOAP response", exception);
    }

    private static final class PrefixAwareSoapActionCallback extends SoapActionCallback {

        private PrefixAwareSoapActionCallback(String soapAction) {
            super(soapAction);
        }

        @Override
        public void doWithMessage(WebServiceMessage message) throws IOException {
            super.doWithMessage(message);
            if (message instanceof SaajSoapMessage soapMessage) {
                try {
                    jakarta.xml.soap.SOAPEnvelope envelope = soapMessage.getSaajMessage().getSOAPPart().getEnvelope();
                    envelope.setPrefix("soap");
                    envelope.getBody().setPrefix("soap");
                } catch (jakarta.xml.soap.SOAPException exception) {
                    throw new PlatformCommunicationException("Unable to prepare SOAP envelope", exception);
                }
            }
        }
    }
}
