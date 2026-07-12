package ht.wifiadmin.matteozovic.wifadmin.wrapper.soap;

import org.springframework.ws.client.support.interceptor.ClientInterceptor;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.client.SoapFaultClientException;




public class SoapFaultInterceptor implements ClientInterceptor {

    @Override
    public boolean handleRequest(MessageContext messageContext) {
         return true;
    }

    @Override
    public boolean handleResponse(MessageContext messageContext) {
        if (messageContext.getResponse() instanceof SoapMessage) {
            SoapMessage soapResponse = (SoapMessage) messageContext.getResponse();
            if (soapResponse.getSoapBody().hasFault()) {
                // Ako ima fault, baci SoapFaultClientException ručno
                throw new SoapFaultClientException(soapResponse);
            }
        }
        return true;
    }

    @Override
    public boolean handleFault(MessageContext messageContext) {
        SoapMessage soapResponse = (SoapMessage) messageContext.getResponse();
        throw new SoapFaultClientException(soapResponse);
    }

    @Override
    public void afterCompletion(MessageContext messageContext, Exception ex) {

    }
}
