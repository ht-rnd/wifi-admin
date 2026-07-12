package hr.ht.rnd.wifiadmin.platform;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;

/**
 * Accepts SOAP responses that have harmless whitespace before an XML declaration.
 * Some SOAP gateways, including the supplied Mockoon template for updates, emit it.
 */
final class WhitespaceTolerantSaajSoapMessageFactory extends SaajSoapMessageFactory {
    @Override
    public SaajSoapMessage createWebServiceMessage(InputStream inputStream) throws IOException {
        var sanitized = new PushbackInputStream(inputStream, 1);
        int next;
        do {
            next = sanitized.read();
        } while (next != -1 && Character.isWhitespace((char) next));
        if (next != -1) {
            sanitized.unread(next);
        }
        return super.createWebServiceMessage(sanitized);
    }
}
