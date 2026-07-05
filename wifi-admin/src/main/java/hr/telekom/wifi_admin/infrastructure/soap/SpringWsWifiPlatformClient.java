package hr.telekom.wifi_admin.infrastructure.soap;
// Paket oznacava infrastructure adapter za SOAP platformu.

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
// Application exception za CPE koji platforma ne poznaje.
import hr.telekom.wifi_admin.application.exception.PlatformCommunicationException;
// Application exception za tehnicke/platformske greske.
import hr.telekom.wifi_admin.config.WifiPlatformProperties;
// Properties klasa sa SOAP URL-om i timeout vrijednostima.
import hr.telekom.wifi_admin.domain.WifiConfiguration;
// Domain model WiFi konfiguracije.
import hr.telekom.wifi_admin.infrastructure.soap.generated.GetCpeIdRequest;
// JAXB generated SOAP request klasa iz WSDL-a.
import hr.telekom.wifi_admin.infrastructure.soap.generated.GetCpeIdResponse;
// JAXB generated SOAP response klasa iz WSDL-a.
import hr.telekom.wifi_admin.infrastructure.soap.generated.UpdateCpeIdRequest;
// JAXB generated SOAP update request klasa iz WSDL-a.
import hr.telekom.wifi_admin.infrastructure.soap.generated.UpdateCpeIdResponse;
// JAXB generated SOAP update response klasa iz WSDL-a.
import hr.telekom.wifi_admin.mapper.WifiSoapMapper;
// Mapper za domain <-> SOAP generated model.
import io.github.resilience4j.bulkhead.Bulkhead;
// Resilience4j bulkhead ogranicava paralelne pozive.
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
// Resilience4j circuit breaker prekida pozive kada platforma pada.
import io.github.resilience4j.ratelimiter.RateLimiter;
// Resilience4j rate limiter ogranicava broj poziva po vremenu.
import io.github.resilience4j.retry.Retry;
// Resilience4j retry ponavlja prolazne greske.
import io.micrometer.core.instrument.Counter;
// Micrometer Counter broji dogadjaje.
import io.micrometer.core.instrument.MeterRegistry;
// Micrometer registry registruje metrike.
import jakarta.xml.bind.JAXBElement;
// JAXB wrapper tip koji se nekad vrati kod XML marshalling-a.
import java.io.IOException;
// IOException koju Spring-WS callback moze baciti.
import java.util.function.Supplier;
// Java funkcionalni interfejs koji predstavlja funkciju bez ulaza.
import org.springframework.stereotype.Component;
// Spring anotacija za bean.
import org.springframework.oxm.UnmarshallingFailureException;
// Spring OXM exception za XML koji se ne moze mapirati u JAXB klase.
import org.springframework.ws.client.WebServiceClientException;
// Bazna Spring-WS greska za SOAP client probleme.
import org.springframework.ws.client.WebServiceTransportException;
// Spring-WS exception za transport/network greske.
import org.springframework.ws.client.core.WebServiceTemplate;
// Spring-WS klijent za SOAP marshalling, slanje i unmarshalling.
import org.springframework.ws.soap.client.SoapFaultClientException;
// Spring-WS exception za SOAP Fault response.
import org.springframework.ws.soap.client.core.SoapActionCallback;
// Spring-WS callback koji postavlja SOAPAction header.
import org.springframework.ws.soap.SoapMessageCreationException;
// Spring-WS exception kada SOAP response nije moguce pretvoriti u SOAP poruku.
import org.springframework.ws.soap.saaj.SaajSoapMessage;
// Spring-WS SAAJ SOAP message implementacija koja daje pristup envelope prefiksima.
import org.springframework.ws.WebServiceMessage;
// Spring-WS genericki message tip.

@Component
// Spring registruje SOAP adapter kao bean.
public class SpringWsWifiPlatformClient implements WifiPlatformClient {
    // Implementira platform client port preko SOAP-a.

    private static final String SOAP_ACTION_GET = "http://wifi-admin.local/platform/v1#getCpeID";
    // SOAPAction vrijednost za getCpeID operaciju.
    private static final String SOAP_ACTION_UPDATE = "http://wifi-admin.local/platform/v1#updateCpeId";
    // SOAPAction vrijednost za updateCpeId operaciju.

    private final WebServiceTemplate webServiceTemplate;
    // Spring-WS template koji salje SOAP requeste.
    private final WifiPlatformProperties properties;
    // Sadrzi URL platforme i timeout konfiguraciju.
    private final WifiSoapMapper mapper;
    // Prevodi domain model u SOAP generated model i obrnuto.
    private final Retry retry;
    // Retry zastita za prolazne greske.
    private final CircuitBreaker circuitBreaker;
    // Circuit breaker zastita za masovne greske platforme.
    private final RateLimiter rateLimiter;
    // Rate limiter zastita za broj poziva po sekundi.
    private final Bulkhead bulkhead;
    // Bulkhead zastita za broj paralelnih poziva.
    private final Counter soapCallCounter;
    // Metrika za ukupan broj SOAP poziva.
    private final Counter soapFailureCounter;
    // Metrika za broj SOAP gresaka.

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
        // Konstruktor kroz koji Spring ubacuje zavisnosti.
        this.webServiceTemplate = webServiceTemplate;
        // Cuva WebServiceTemplate.
        this.properties = properties;
        // Cuva platform properties.
        this.mapper = mapper;
        // Cuva SOAP mapper.
        this.retry = wifiPlatformRetry;
        // Cuva Retry bean.
        this.circuitBreaker = wifiPlatformCircuitBreaker;
        // Cuva CircuitBreaker bean.
        this.rateLimiter = wifiPlatformRateLimiter;
        // Cuva RateLimiter bean.
        this.bulkhead = wifiPlatformBulkhead;
        // Cuva Bulkhead bean.
        this.soapCallCounter = Counter.builder("wifi.soap.calls").register(meterRegistry);
        // Registruje metriku koja broji SOAP pozive.
        this.soapFailureCounter = Counter.builder("wifi.soap.failures").register(meterRegistry);
        // Registruje metriku koja broji SOAP greske.
    }
    // Zatvara konstruktor.

    @Override
    // Implementira metodu iz interfejsa.
    public WifiConfiguration getByCpeId(String cpeId) {
        // Dohvata WiFi konfiguraciju za jedan CPE.
        GetCpeIdRequest request = new GetCpeIdRequest();
        // Pravi generated SOAP request objekat.
        request.setCpeId(cpeId);
        // Postavlja CPE ID u SOAP request.

        GetCpeIdResponse response = send(request, SOAP_ACTION_GET, GetCpeIdResponse.class);
        // Salje SOAP request i ocekuje GetCpeIdResponse.
        return mapper.toDomain(response.getConfiguration());
        // SOAP response konfiguraciju prevodi u domain model.
    }
    // Zatvara getByCpeId metodu.

    @Override
    // Implementira update metodu iz interfejsa.
    public WifiConfiguration update(WifiConfiguration configuration) {
        // Salje promjenu WiFi konfiguracije platformi.
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        // Pravi generated SOAP update request.
        request.setConfiguration(mapper.toSoap(configuration));
        // Domain konfiguraciju prevodi u SOAP model i stavlja u request.

        UpdateCpeIdResponse response = send(request, SOAP_ACTION_UPDATE, UpdateCpeIdResponse.class);
        // Salje SOAP update i ocekuje UpdateCpeIdResponse.
        return mapper.toDomain(response.getConfiguration());
        // Vraca platformom potvrdjenu konfiguraciju kao domain model.
    }
    // Zatvara update metodu.

    private <T> T send(Object request, String soapAction, Class<T> responseType) {
        // Genericka metoda za slanje SOAP requesta.
        Supplier<T> soapCall = () -> doSend(request, soapAction, responseType);
        // Pakuje SOAP poziv u Supplier da ga Resilience4j moze dekorisati.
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
        // Eksplicitan redoslijed zastita: RateLimiter -> Bulkhead -> CircuitBreaker -> Retry -> SOAP call.
        return protectedCall.get();
        // Izvrsava zasticeni SOAP poziv.
    }
    // Zatvara send metodu.

    private <T> T doSend(Object request, String soapAction, Class<T> responseType) {
        // Stvarno salje SOAP request bez resilience dekoratora.
        soapCallCounter.increment();
        // Uvecava metriku ukupnih SOAP poziva.
        try {
            // Pocetak SOAP try bloka.
            Object response = webServiceTemplate.marshalSendAndReceive(
                    // Java request pretvara u SOAP XML, salje ga i response vraca kao Java objekat.
                    properties.url(),
                    // URL SOAP platforme.
                    request,
                    // SOAP request objekat.
                    new PrefixAwareSoapActionCallback(soapAction)
                    // Postavlja SOAPAction header.
            );
            // Zatvara marshalSendAndReceive poziv.
            return responseType.cast(unwrap(response));
            // Unwrapuje response i castuje ga u ocekivani tip.
        } catch (SoapFaultClientException exception) {
            // Hvata SOAP Fault response.
            soapFailureCounter.increment();
            // Uvecava metriku SOAP gresaka.
            throw mapSoapFault(exception);
            // SOAP Fault prevodi u application exception.
        } catch (WebServiceTransportException exception) {
            // Hvata network/timeout greske.
            soapFailureCounter.increment();
            // Uvecava metriku SOAP gresaka.
            throw new PlatformCommunicationException("Unable to communicate with SOAP platform", exception);
            // Baca application exception za HTTP 502 mapiranje.
        } catch (UnmarshallingFailureException exception) {
            // Hvata XML response koji JAXB ne moze mapirati u generated klase.
            soapFailureCounter.increment();
            // Uvecava metriku SOAP gresaka.
            throw mapUnmarshallingFailure(exception);
            // Baca kontrolisanu application gresku umjesto raw 500 odgovora.
        } catch (SoapMessageCreationException exception) {
            // Hvata response koji nije validna SOAP poruka.
            soapFailureCounter.increment();
            // Uvecava metriku SOAP gresaka.
            throw new PlatformCommunicationException("Unable to parse SOAP response", exception);
            // Pretvara SOAP parsing problem u kontrolisani HTTP 502.
        } catch (WebServiceClientException exception) {
            // Hvata ostale Spring-WS client greske koje nisu SOAP Fault ili transport timeout.
            soapFailureCounter.increment();
            // Uvecava metriku SOAP gresaka.
            throw new PlatformCommunicationException("SOAP platform call failed", exception);
            // Baca kontrolisanu application gresku za HTTP 502 mapiranje.
        } catch (ClassCastException exception) {
            // Hvata neocekivan tip SOAP response-a.
            soapFailureCounter.increment();
            // Uvecava metriku SOAP gresaka.
            throw new PlatformCommunicationException("Unexpected SOAP response type", exception);
            // Baca application exception jer platforma nije vratila ocekivan ugovor.
        }
        // Zatvara try/catch blok.
    }
    // Zatvara doSend metodu.

    private Object unwrap(Object response) {
        // Pomocna metoda za skidanje JAXB wrappera.
        return response instanceof JAXBElement<?> element ? element.getValue() : response;
        // Ako je response JAXBElement, uzima value; inace vraca response direktno.
    }
    // Zatvara unwrap metodu.

    private RuntimeException mapSoapFault(SoapFaultClientException exception) {
        // Prevodi SOAP Fault u application exception.
        String fault = exception.getFaultStringOrReason();
        // Cita SOAP fault poruku.
        if (fault != null && fault.toLowerCase().contains("not found")) {
            // Ako fault kaze not found, tretira se kao CPE 404.
            return new CpeNotFoundException(fault);
            // Vraca exception koji API sloj mapira u HTTP 404.
        }
        // Zatvara if blok.
        return new PlatformCommunicationException("SOAP platform returned fault: " + fault);
        // Sve ostale SOAP fault greske mapira kao platform communication error.
    }
    // Zatvara mapSoapFault metodu.

    private RuntimeException mapUnmarshallingFailure(UnmarshallingFailureException exception) {
        // Prevodi JAXB parse gresku u poslovnu ili tehnicku gresku.
        String message = exception.getMostSpecificCause().getMessage();
        // Uzima najkonkretniju poruku iz JAXB exception-a.
        if (message != null && message.contains("Fault")) {
            // Mockoon nekad vrati SOAP Fault uz HTTP 200, pa ga JAXB vidi kao neocekivan Fault element.
            return new CpeNotFoundException("CPE not found");
            // Za ovaj WSDL/mock Fault na get/update znaci da platforma ne poznaje CPE.
        }
        // Zatvara if blok.
        return new PlatformCommunicationException("Unable to parse SOAP response", exception);
        // Sve ostale JAXB greske ostaju platform communication greske.
    }
    // Zatvara mapUnmarshallingFailure metodu.

    private static final class PrefixAwareSoapActionCallback extends SoapActionCallback {
        // Callback koji osim SOAPAction-a stabilizuje SOAP envelope prefix za Mockoon.

        private PrefixAwareSoapActionCallback(String soapAction) {
            // Konstruktor prima SOAPAction.
            super(soapAction);
            // Prosledjuje SOAPAction Spring-ovom callback-u.
        }
        // Zatvara konstruktor.

        @Override
        // Override metode koju Spring-WS poziva prije slanja poruke.
        public void doWithMessage(WebServiceMessage message) throws IOException {
            // Dobija SOAP poruku neposredno prije slanja.
            super.doWithMessage(message);
            // Prvo postavlja SOAPAction kroz baznu klasu.
            if (message instanceof SaajSoapMessage soapMessage) {
                // Provjerava da je poruka SAAJ SOAP message.
                try {
                    // SAAJ metode bacaju SOAPException.
                    jakarta.xml.soap.SOAPEnvelope envelope = soapMessage.getSaajMessage().getSOAPPart().getEnvelope();
                    // Uzima stvarni SAAJ envelope.
                    envelope.setPrefix("soap");
                    // Postavlja envelope prefix na soap jer Mockoon cita soap:Envelope.
                    envelope.getBody().setPrefix("soap");
                    // Postavlja body prefix na soap jer Mockoon cita soap:Body.
                } catch (jakarta.xml.soap.SOAPException exception) {
                    // Ako prefix nije moguce postaviti, poruka se i dalje salje.
                    throw new PlatformCommunicationException("Unable to prepare SOAP envelope", exception);
                    // Pretvara SAAJ gresku u application exception.
                }
                // Zatvara try/catch.
            }
            // Zatvara if blok.
        }
        // Zatvara doWithMessage metodu.
    }
    // Zatvara PrefixAwareSoapActionCallback klasu.
}
// Zatvara SpringWsWifiPlatformClient klasu.
