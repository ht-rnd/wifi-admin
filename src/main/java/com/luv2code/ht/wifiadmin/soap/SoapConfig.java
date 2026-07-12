package com.luv2code.ht.wifiadmin.soap;

import com.luv2code.ht.wifiadmin.exception.WifiPlatformException;
import local.wifi_admin.platform.v1.GetCpeIdRequest;
import local.wifi_admin.platform.v1.GetCpeIdResponse;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import local.wifi_admin.platform.v1.WifiConfigurationType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.client.support.interceptor.ClientInterceptor;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.SoapMessage;

import java.util.Map;

@Configuration
@RequiredArgsConstructor
public class SoapConfig {

    private final SoapProperties properties;

    @Bean
    Jaxb2Marshaller marshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setClassesToBeBound(
                GetCpeIdRequest.class,
                GetCpeIdResponse.class,
                UpdateCpeIdRequest.class,
                UpdateCpeIdResponse.class,
                WifiConfigurationType.class
        );

        marshaller.setMarshallerProperties(Map.of(
                "org.glassfish.jaxb.namespacePrefixMapper",
                new SoapNamespacePrefixMapper()
        ));

        return marshaller;
    }

    @Bean
    WebServiceTemplate webServiceTemplate(Jaxb2Marshaller marshaller) {
        WebServiceTemplate template = new WebServiceTemplate();

        template.setMarshaller(marshaller);
        template.setUnmarshaller(marshaller);
        template.setDefaultUri(properties.getEndpoint());

        template.setCheckConnectionForError(false);
        template.setCheckConnectionForFault(false);

        template.setInterceptors(new ClientInterceptor[] {
                new ClientInterceptor() {
                    @Override
                    public boolean handleRequest(MessageContext messageContext) {
                        if (messageContext.getRequest() instanceof org.springframework.ws.soap.saaj.SaajSoapMessage saajMessage) {
                            try {
                                jakarta.xml.soap.SOAPEnvelope envelope = saajMessage.getSaajMessage().getSOAPPart().getEnvelope();
                                jakarta.xml.soap.SOAPBody body = envelope.getBody();
                                jakarta.xml.soap.SOAPHeader header = envelope.getHeader();

                                envelope.removeNamespaceDeclaration("SOAP-ENV");

                                envelope.addNamespaceDeclaration("soap", "http://schemas.xmlsoap.org/soap/envelope/");

                                envelope.setPrefix("soap");
                                body.setPrefix("soap");
                                if (header != null) {
                                    header.setPrefix("soap");
                                }
                            } catch (jakarta.xml.soap.SOAPException e) {
                                throw new WifiPlatformException("Failed to modify SOAP envelope prefix", e);
                            }
                        }
                        return true;
                    }

                    @Override
                    public boolean handleResponse(MessageContext messageContext) { return true; }
                    @Override
                    public boolean handleFault(MessageContext messageContext) { return true; }
                    @Override
                    public void afterCompletion(MessageContext messageContext, Exception ex) {}
                }
        });

        template.setFaultMessageResolver(message -> {
            SoapFault fault = ((SoapMessage) message).getSoapBody().getFault();
            throw new WifiPlatformException(fault.getFaultStringOrReason(), null);
        });

        return template;
    }
}