package hr.ht.wifi_admin.soap;

import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPHeader;

import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.support.interceptor.ClientInterceptorAdapter;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.soap.saaj.SaajSoapMessage;

class WifiPlatformSoapEnvelopePrefixInterceptor extends ClientInterceptorAdapter {

    private static final String ENVELOPE_PREFIX = "soap";

    @Override
    public boolean handleRequest(MessageContext messageContext) throws WebServiceClientException {
        WebServiceMessage request = messageContext.getRequest();
        if (request instanceof SaajSoapMessage saajSoapMessage) {
            try {
                SOAPEnvelope envelope = saajSoapMessage.getSaajMessage().getSOAPPart().getEnvelope();
                envelope.setPrefix(ENVELOPE_PREFIX);
                SOAPHeader header = envelope.getHeader();
                if (header != null) {
                    header.setPrefix(ENVELOPE_PREFIX);
                }
                envelope.getBody().setPrefix(ENVELOPE_PREFIX);
            }
            catch (SOAPException e) {
                throw new IllegalStateException("Failed to rewrite SOAP envelope prefix", e);
            }
        }
        return true;
    }
}
