package ht.wifiadmin.matteozovic.wifadmin.soap;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.ws.client.WebServiceClientException;
import org.springframework.ws.client.support.interceptor.ClientInterceptor;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Profile("dev")
public class SoapLoggingInterceptor implements ClientInterceptor {

    private static final Logger log = LoggerFactory.getLogger(SoapLoggingInterceptor.class);

    @Override
    public boolean handleRequest(MessageContext messageContext) {

        logMessage("SOAP REQUEST", messageContext.getRequest());

        return true;
    }

    @Override
    public boolean handleResponse(MessageContext messageContext) {
        logMessage("SOAP RESPONSE", messageContext.getResponse());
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
        logMessage("SOAP FAULT", messageContext.getResponse());
        return true;
    }

    @Override
    public void afterCompletion(MessageContext messageContext, Exception ex) {
        if (ex != null) {
            log.error("SOAP ERROR: " + ex.getMessage());
        }
    }
    private void logMessage(String label, org.springframework.ws.WebServiceMessage message) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            message.writeTo(out);
            log.debug(label + ":\n" + maskPasswordInXml(out.toString(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.error(label + " logging failed: " + e.getMessage());
        }
    }

    private String maskPasswordInXml(String xml) {
        if (xml == null) {
            return null;
        }

        Pattern pattern = Pattern.compile(
                "(?is)(<[^>]*password[^>]*>)(.*?)(</[^>]*password>)"
        );

        Matcher matcher = pattern.matcher(xml);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String password = matcher.group(2);
            String maskedPassword = password.replaceAll("(?s).", "*");

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(
                            matcher.group(1) + maskedPassword + matcher.group(3)
                    )
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }
}
