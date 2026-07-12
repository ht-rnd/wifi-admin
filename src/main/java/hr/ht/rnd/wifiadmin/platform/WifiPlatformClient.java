package hr.ht.rnd.wifiadmin.platform;

import hr.ht.rnd.wifiadmin.api.WifiBand;
import hr.ht.rnd.wifiadmin.api.WifiConfiguration;
import hr.ht.rnd.wifiadmin.platform.soap.generated.EncryptionType;
import hr.ht.rnd.wifiadmin.platform.soap.generated.GetCpeIdRequest;
import hr.ht.rnd.wifiadmin.platform.soap.generated.GetCpeIdResponse;
import hr.ht.rnd.wifiadmin.platform.soap.generated.UpdateCpeIdRequest;
import hr.ht.rnd.wifiadmin.platform.soap.generated.UpdateCpeIdResponse;
import hr.ht.rnd.wifiadmin.platform.soap.generated.WifiBandType;
import hr.ht.rnd.wifiadmin.platform.soap.generated.WifiConfigurationType;
import java.io.IOException;
import jakarta.xml.soap.SOAPException;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessage;

@Component
public class WifiPlatformClient {
    private static final String ACTION = "http://wifi-admin.local/platform/v1#";
    private final WebServiceTemplate template;

    public WifiPlatformClient(WebServiceTemplate template) {
        this.template = template;
    }

    public WifiConfiguration get(String cpeId) {
        var request = new GetCpeIdRequest();
        request.setCpeId(cpeId);
        var response = (GetCpeIdResponse) template.marshalSendAndReceive(
                request, soapCallback("getCpeID"));
        if (response == null || response.getConfiguration() == null) {
            throw new PlatformCommunicationException("Platform returned an empty response");
        }
        return fromSoap(response.getConfiguration());
    }

    public WifiConfiguration update(WifiConfiguration configuration) {
        var request = new UpdateCpeIdRequest();
        request.setConfiguration(toSoap(configuration));
        var response = (UpdateCpeIdResponse) template.marshalSendAndReceive(
                request, soapCallback("updateCpeId"));
        if (response == null || response.getConfiguration() == null) {
            throw new PlatformCommunicationException("Platform returned an empty response");
        }
        return fromSoap(response.getConfiguration());
    }

    private WifiConfigurationType toSoap(WifiConfiguration source) {
        var target = new WifiConfigurationType();
        target.setCpeId(source.cpeId());
        target.setWifiBand(WifiBandType.fromValue(source.wifiBand().name()));
        target.setSsid(source.ssid());
        target.setEncryptionType(EncryptionType.fromValue(source.effectiveEncryptionType().name()));
        target.setPassword(source.password());
        return target;
    }

    private org.springframework.ws.client.core.WebServiceMessageCallback soapCallback(String operation) {
        return message -> {
            ((SoapMessage) message).setSoapAction(ACTION + operation);
            try {
                var envelope = ((SaajSoapMessage) message).getSaajMessage().getSOAPPart().getEnvelope();
                envelope.setPrefix("soap");
                envelope.getHeader().setPrefix("soap");
                envelope.getBody().setPrefix("soap");
            } catch (SOAPException exception) {
                throw new IOException("Could not configure SOAP envelope", exception);
            }
        };
    }

    private WifiConfiguration fromSoap(WifiConfigurationType source) {
        var encryption = source.getEncryptionType() == null
                ? hr.ht.rnd.wifiadmin.api.EncryptionType.OPEN
                : hr.ht.rnd.wifiadmin.api.EncryptionType.valueOf(source.getEncryptionType().value());
        return new WifiConfiguration(source.getCpeId(), WifiBand.valueOf(source.getWifiBand().value()),
                source.getSsid(), encryption, source.getPassword());
    }
}
