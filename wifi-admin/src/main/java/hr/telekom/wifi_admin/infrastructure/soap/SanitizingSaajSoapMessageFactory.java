package hr.telekom.wifi_admin.infrastructure.soap;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;

public class SanitizingSaajSoapMessageFactory extends SaajSoapMessageFactory {

    @Override
    public SaajSoapMessage createWebServiceMessage(InputStream inputStream) throws IOException {
        byte[] originalBody = inputStream.readAllBytes();
        byte[] sanitizedBody = sanitizeBeforeXml(originalBody);
        return super.createWebServiceMessage(new ByteArrayInputStream(sanitizedBody));
    }

    private byte[] sanitizeBeforeXml(byte[] originalBody) {
        String responseBody = new String(originalBody, StandardCharsets.UTF_8);
        int xmlStart = responseBody.indexOf('<');
        if (xmlStart <= 0) {
            return originalBody;
        }
        return responseBody.substring(xmlStart).getBytes(StandardCharsets.UTF_8);
    }
}
