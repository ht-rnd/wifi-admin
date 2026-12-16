package hr.ht.wifiadmin.soap;

import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.soap.generated.GetCpeIdRequest;
import hr.ht.wifiadmin.soap.generated.GetCpeIdResponse;
import hr.ht.wifiadmin.soap.generated.UpdateCpeIdRequest;
import hr.ht.wifiadmin.soap.generated.UpdateCpeIdResponse;
import java.util.Locale;
import javax.xml.namespace.QName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;
import org.springframework.ws.soap.client.core.SoapActionCallback;

/**
 * SOAP klijent prema vanjskoj WiFi platformi (wsdl/wifi-platform.wsdl).
 *
 * <p>Prema ostatku aplikacije radi samo s {@link WifiConfigurationDto}; SOAP/JAXB detalji
 * ostaju unutar ovog paketa. Greške platforme prevodi u {@link CpeNotFoundException}
 * ili {@link PlatformException}.
 */
@Component
public class WifiPlatformClient {

    static final String PLATFORM_NS = "http://wifi-admin.local/platform/v1";
    static final String PLATFORM_PREFIX = "tns";
    static final String SOAP_ACTION_GET = PLATFORM_NS + "#getCpeID";
    static final String SOAP_ACTION_UPDATE = PLATFORM_NS + "#updateCpeId";

    private static final String NOT_FOUND_FAULT_CODE = "NotFound";
    private static final String NOT_FOUND_FAULT_TEXT = "not found";

    private static final Logger log = LoggerFactory.getLogger(WifiPlatformClient.class);

    private final WebServiceTemplate webServiceTemplate;

    public WifiPlatformClient(WebServiceTemplate platformWebServiceTemplate) {
        this.webServiceTemplate = platformWebServiceTemplate;
    }

    /** SOAP operacija {@code getCpeID}: dohvat WiFi konfiguracije CPE-a. */
    public WifiConfigurationDto getConfiguration(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);

        if (call(SOAP_ACTION_GET, cpeId, request) instanceof GetCpeIdResponse response
                && response.getConfiguration() != null) {
            return WifiMapper.toDto(response.getConfiguration());
        }
        throw new PlatformException("Neočekivan odgovor platforme za getCpeID");
    }

    /** SOAP operacija {@code updateCpeId}: promjena WiFi konfiguracije CPE-a. */
    public WifiConfigurationDto updateConfiguration(WifiConfigurationDto configuration) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        request.setConfiguration(WifiMapper.toSoap(configuration));

        if (call(SOAP_ACTION_UPDATE, configuration.cpeId(), request) instanceof UpdateCpeIdResponse response
                && response.getConfiguration() != null) {
            return WifiMapper.toDto(response.getConfiguration());
        }
        throw new PlatformException("Neočekivan odgovor platforme za updateCpeId");
    }

    /** Pošalje SOAP zahtjev i greške platforme prevede u naše iznimke (404 / 502). */
    private Object call(String soapAction, String cpeId, Object request) {
        try {
            return webServiceTemplate.marshalSendAndReceive(request, new SoapActionCallback(soapAction));
        } catch (SoapFaultClientException e) {
            if (isNotFound(e)) {
                throw new CpeNotFoundException(cpeId);
            }
            log.warn("SOAP fault za cpeId={}: {}", cpeId, e.getFaultStringOrReason());
            throw new PlatformException("Platforma je vratila grešku: " + e.getFaultStringOrReason(), e);
        } catch (WebServiceIOException e) {
            log.warn("Platforma nedostupna za cpeId={}: {}", cpeId, e.getMessage());
            throw new PlatformException("Platforma nije dostupna ili nije odgovorila na vrijeme", e);
        } catch (RuntimeException e) {
            // HTTP greška (npr. 500), neispravan XML odgovor ili odgovor koji ne odgovara WSDL-u
            log.warn("SOAP poziv nije uspio za cpeId={}", cpeId, e);
            throw new PlatformException("Greška u komunikaciji s platformom", e);
        }
    }

    /**
     * Platforma za nepostojeći CPE vraća fault s faultcode {@code tns:NotFound}.
     * Prefiks tns u faultu nije deklariran pa čitanje faultcode-a može puknuti; tada
     * se oslanjamo na faultstring ("CPE not found ...").
     */
    private static boolean isNotFound(SoapFaultClientException e) {
        try {
            QName code = e.getFaultCode();
            if (code != null && NOT_FOUND_FAULT_CODE.equals(code.getLocalPart())) {
                return true;
            }
        } catch (RuntimeException ignored) {
            // nastavljamo s faultstring provjerom
        }
        String reason = e.getFaultStringOrReason();
        return reason != null && reason.toLowerCase(Locale.ROOT).contains(NOT_FOUND_FAULT_TEXT);
    }
}
