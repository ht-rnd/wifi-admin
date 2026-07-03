package hr.ht.wifi_admin.soap;

import org.springframework.stereotype.Component;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.core.SoapActionCallback;

import hr.ht.wifi_admin.soap.gen.GetCpeIdRequest;
import hr.ht.wifi_admin.soap.gen.GetCpeIdResponse;
import hr.ht.wifi_admin.soap.gen.UpdateCpeIdRequest;
import hr.ht.wifi_admin.soap.gen.UpdateCpeIdResponse;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;

@Component
public class WifiPlatformClient {

    private static final String NAMESPACE = "http://wifi-admin.local/platform/v1";

    private final WebServiceTemplate webServiceTemplate;

    public WifiPlatformClient(WebServiceTemplate wifiPlatformWebServiceTemplate) {
        this.webServiceTemplate = wifiPlatformWebServiceTemplate;
    }

    public WifiConfigurationType getCpeId(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);

        GetCpeIdResponse response = (GetCpeIdResponse) webServiceTemplate.marshalSendAndReceive(
                request,
                new SoapActionCallback(NAMESPACE + "#getCpeID"));

        return response.getConfiguration();
    }

    public WifiConfigurationType updateCpeId(WifiConfigurationType configuration) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        request.setConfiguration(configuration);

        UpdateCpeIdResponse response = (UpdateCpeIdResponse) webServiceTemplate.marshalSendAndReceive(
                request,
                new SoapActionCallback(NAMESPACE + "#updateCpeId"));

        return response.getConfiguration();
    }
}