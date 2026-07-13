package hr.vviskov.wifiadmin.platform;

import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.CpeNotFoundException;
import hr.vviskov.wifiadmin.domain.exception.PlatformException;
import hr.vviskov.wifiadmin.platform.generated.GetCpeIdRequest;
import hr.vviskov.wifiadmin.platform.generated.GetCpeIdResponse;
import hr.vviskov.wifiadmin.platform.generated.UpdateCpeIdRequest;
import hr.vviskov.wifiadmin.platform.generated.UpdateCpeIdResponse;
import hr.vviskov.wifiadmin.platform.generated.WifiPlatformPortType;
import jakarta.xml.ws.WebServiceException;
import jakarta.xml.ws.soap.SOAPFaultException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.binding.soap.SoapFault;
import org.springframework.stereotype.Component;

import javax.xml.namespace.QName;

@Slf4j
@Component
@RequiredArgsConstructor
public class WifiPlatformAdapter {

    private static final String NOT_FOUND_FAULT_CODE = "NotFound";

    private final WifiPlatformPortType port;
    private final PlatformMapper mapper;

    public WifiConfiguration getConfiguration(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);
        try {
            GetCpeIdResponse response = port.getCpeID(request);
            return mapper.toDomain(requireConfiguration(response.getConfiguration(), "getCpeID", cpeId));
        } catch (WebServiceException ex) {
            throw translate(ex, cpeId, "getCpeID");
        }
    }

    public WifiConfiguration updateConfiguration(WifiConfiguration configuration) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        request.setConfiguration(mapper.toPlatform(configuration));
        try {
            UpdateCpeIdResponse response = port.updateCpeId(request);
            return mapper.toDomain(
                    requireConfiguration(response.getConfiguration(), "updateCpeId", configuration.cpeId()));
        } catch (WebServiceException ex) {
            throw translate(ex, configuration.cpeId(), "updateCpeId");
        }
    }

    private static hr.vviskov.wifiadmin.platform.generated.WifiConfigurationType requireConfiguration(
            hr.vviskov.wifiadmin.platform.generated.WifiConfigurationType configuration,
            String operation,
            String cpeId) {
        if (configuration == null) {
            throw new PlatformException(
                    "Platform %s for '%s' returned response without configuration".formatted(operation, cpeId),
                    null);
        }
        return configuration;
    }

    private RuntimeException translate(WebServiceException ex, String cpeId, String operation) {
        SoapFault cxfFault = findCause(ex, SoapFault.class);
        if (cxfFault != null) {
            return translateFault(cxfFault.getFaultCode(), cxfFault.getMessage(), cpeId, ex);
        }
        SOAPFaultException jaxwsFault = findCause(ex, SOAPFaultException.class);
        if (jaxwsFault != null && jaxwsFault.getFault() != null) {
            QName code = jaxwsFault.getFault().getFaultCodeAsQName();
            return translateFault(code, jaxwsFault.getFault().getFaultString(), cpeId, ex);
        }
        return new PlatformException("Failed to call platform %s for '%s'".formatted(operation, cpeId), ex);
    }

    private RuntimeException translateFault(QName faultCode, String faultString, String cpeId, Throwable cause) {
        String local = faultCode != null ? faultCode.getLocalPart() : null;
        log.warn("SOAP fault from platform: code='{}' message='{}'", local, faultString);
        if (NOT_FOUND_FAULT_CODE.equalsIgnoreCase(local)) {
            return new CpeNotFoundException(cpeId);
        }
        return new PlatformException("Platform fault: %s".formatted(faultString), cause);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> T findCause(Throwable throwable, Class<T> type) {
        Throwable current = throwable;
        while (current != null) {
            if (type.isInstance(current)) {
                return (T) current;
            }
            current = current.getCause();
        }
        return null;
    }
}
