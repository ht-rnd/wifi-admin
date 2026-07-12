package com.luv2code.ht.wifiadmin.soap;

import com.luv2code.ht.wifiadmin.exception.WifiPlatformException;
import com.luv2code.ht.wifiadmin.exception.WifiPlatformUnavailableException;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.client.SoapFaultClientException;

@Service
@RequiredArgsConstructor
public class WifiPlatformSoapClient {

    private final WebServiceTemplate webServiceTemplate;
    private final SoapProperties properties;

    public UpdateCpeIdResponse updateCpeId(UpdateCpeIdRequest request) {
        try {
            return (UpdateCpeIdResponse) webServiceTemplate
                    .marshalSendAndReceive(
                            request,
                            message -> ((SoapMessage) message)
                                    .setSoapAction(
                                            properties.getActions()
                                                    .getUpdateCpeId()
                                    )
                    );

        } catch (SoapFaultClientException e) {
            throw new WifiPlatformException("WiFi platform returned SOAP fault", e);

        } catch (WebServiceIOException e) {
            throw new WifiPlatformUnavailableException("WiFi platform is unavailable", e);
        }
    }
}