package ht.wifiadmin.matteozovic.wifadmin.client;


import ht.wifiadmin.matteozovic.wifadmin.config.SoapProperties;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.WiFiBand;
import ht.wifiadmin.matteozovic.wifadmin.soap.WiFiMapper;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import local.wifi_admin.platform.v1.*;
import org.springframework.http.HttpStatus;

import org.springframework.oxm.UnmarshallingFailureException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.core.WebServiceMessageCallback;
import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.client.SoapFaultClientException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import java.text.MessageFormat;

public class SOAPClient extends WebServiceGatewaySupport {
//    private final SoapProperties soapProperties;

    private static final String NAMESPACE = "http://wifi-admin.local/platform/v1";
    private final String getCPESoapAction;
    private final String updateCPESoapAction;
    private final WiFiMapper wifiMapper;

    public SOAPClient(String getCPESoapAction,String updateCPESoapAction, WiFiMapper wifiMapper) {

        this.wifiMapper = wifiMapper;
        this.getCPESoapAction=getCPESoapAction;
        this.updateCPESoapAction=updateCPESoapAction;
    }

    public WiFiConfigurationResponse getWiFiConfiguration(String cpeId) {
        try {
            GetCpeIdRequest request = new GetCpeIdRequest();
            request.setCpeId(cpeId);
            logger.info("Using SAOP action:" + getCPESoapAction);
            logger.info("Using URI:" + getDefaultUri());
            GetCpeIdResponse soapResponse=(GetCpeIdResponse) getWebServiceTemplate().marshalSendAndReceive(request, soapEnvelopeCallback(getCPESoapAction));
            return mapResponse(soapResponse.getConfiguration());

        } catch (SoapFaultClientException | WebServiceIOException exception) {

            throw mapSoapFault(exception, cpeId);
        } catch (UnmarshallingFailureException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    MessageFormat.format("SOAP platform returned fault: {0} ",
                            exception)
            );
        }
    }

    public WiFiConfigurationResponse putWiFiConfiguration(WiFiConfigurationRequest wiFiConfigurationRequest) {
        UpdateCpeIdRequest request = wifiMapper.toSoapUpdateRequest(wiFiConfigurationRequest);
        try {
            logger.info("Using SAOP action:" + updateCPESoapAction);
            logger.info("Using URI:" + getDefaultUri());
            UpdateCpeIdResponse soapResponse=(UpdateCpeIdResponse) getWebServiceTemplate().marshalSendAndReceive(request, soapEnvelopeCallback(updateCPESoapAction));


            return mapResponse(soapResponse.getConfiguration());
        } catch (SoapFaultClientException | WebServiceIOException  exception) {
            throw mapSoapFault(exception, wiFiConfigurationRequest.cpeId());
        } catch (UnmarshallingFailureException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    MessageFormat.format("SOAP platform returned fault: {0} ",
                            exception)
            );
        }
    }


    private ResponseStatusException mapSoapFault(Exception exception, String cpeId) {
        if (exception instanceof SoapFaultClientException) {
            SoapFaultClientException soapFaultClientException = ((SoapFaultClientException) exception);
            String faultCode = soapFaultClientException.getFaultCode() != null ? soapFaultClientException.getFaultCode().getLocalPart() : "";
            String faultString = soapFaultClientException.getFaultStringOrReason();
            if (faultCode.contains("NotFound") ||(faultString!=null&&faultString.contains("CPE not found"))) {
                return new ResponseStatusException(HttpStatus.NOT_FOUND, MessageFormat.format("CPE {0} not found", cpeId));
            }

        } else if (exception instanceof WebServiceIOException) {
            WebServiceIOException webServiceIOException = ((WebServiceIOException) exception);
            return new ResponseStatusException(HttpStatus.BAD_GATEWAY,MessageFormat.format("Connection error cause: {0}",webServiceIOException.getLocalizedMessage()));
        }
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                MessageFormat.format("SOAP platform returned fault ",null)
        );


    }

    private WebServiceMessageCallback soapEnvelopeCallback(String soapAction) {
        return message -> {
            SoapMessage soapMessage = (SoapMessage) message;
            soapMessage.setSoapAction(soapAction);

            SaajSoapMessage saajSoapMessage = (SaajSoapMessage) message;
            SOAPMessage saajMessage = saajSoapMessage.getSaajMessage();


            try {
                SOAPEnvelope envelope = saajMessage.getSOAPPart().getEnvelope();
                envelope.removeNamespaceDeclaration(envelope.getPrefix());

                // postavi novi prefix
                envelope.setPrefix("soap");
                envelope.addNamespaceDeclaration(
                        "soap",
                        "http://schemas.xmlsoap.org/soap/envelope/"
                );

                envelope.getHeader().setPrefix("soap");
                envelope.getBody().setPrefix("soap");
                envelope.addNamespaceDeclaration("tns", NAMESPACE);

                saajMessage.saveChanges();
            } catch (SOAPException e) {
                throw new RuntimeException();
            }

        };
    }

    private WiFiConfigurationResponse mapResponse(WifiConfigurationType configurationResponse){
        return new WiFiConfigurationResponse(configurationResponse.getCpeId(),
                WiFiBand.valueOf(configurationResponse.getWifiBand().value()),
                configurationResponse.getSsid(),
                configurationResponse.getEncryptionType()==null? Encryption.OPEN:Encryption.valueOf(configurationResponse.getEncryptionType().value()),
                configurationResponse.getPassword());
    }


}
