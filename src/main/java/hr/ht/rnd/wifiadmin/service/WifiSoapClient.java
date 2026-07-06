package hr.ht.rnd.wifiadmin.service;

import hr.ht.rnd.wifiadmin.wsdl.GetCpeIdRequest;
import hr.ht.rnd.wifiadmin.wsdl.GetCpeIdResponse;
import hr.ht.rnd.wifiadmin.wsdl.UpdateCpeIdRequest;
import hr.ht.rnd.wifiadmin.wsdl.UpdateCpeIdResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.core.SoapActionCallback;

@Service
public class WifiSoapClient {

    @Autowired
    private WebServiceTemplate webServiceTemplate;

    public GetCpeIdResponse getWifiParameter(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);

        return (GetCpeIdResponse) webServiceTemplate.marshalSendAndReceive(
                request,
                new SoapActionCallback("getCpeId")
        );
    }

    public UpdateCpeIdResponse updateWifiParameter(UpdateCpeIdRequest request) {
        return (UpdateCpeIdResponse) webServiceTemplate.marshalSendAndReceive(
                request,
                new SoapActionCallback("http://wifi-admin.local/platform/v1#updateCpeId")
        );
    }
}