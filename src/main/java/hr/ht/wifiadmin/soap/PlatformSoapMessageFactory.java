package hr.ht.wifiadmin.soap;

import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPHeader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;

/**
 * Pravi i čita SOAP omotnice u obliku koji platforma (mock) očekuje.
 *
 * <ul>
 *   <li><b>Slanje:</b> omotnica s prefiksom {@code soap:} umjesto Springovog {@code SOAP-ENV:},
 *       jer mock čita polja po točnim nazivima ({@code soap:Envelope.soap:Body...}).</li>
 *   <li><b>Primanje:</b> preskače prazne znakove prije {@code <?xml ...?>}. Mock na
 *       {@code updateCpeId} odgovara s praznim redom na početku, što XML ne dopušta.</li>
 * </ul>
 *
 * Prefiks {@code tns:} za sadržaj poruke postavlja marshaller (vidi {@link SoapConfig}).
 */
public class PlatformSoapMessageFactory extends SaajSoapMessageFactory {

    private static final String SOAP_PREFIX = "soap";

    /** Odlazna poruka: prazna omotnica sa soap: prefiksom. */
    @Override
    public SaajSoapMessage createWebServiceMessage() {
        SaajSoapMessage message = super.createWebServiceMessage();
        try {
            SOAPEnvelope envelope = message.getSaajMessage().getSOAPPart().getEnvelope();
            String oldPrefix = envelope.getPrefix();

            envelope.addNamespaceDeclaration(SOAP_PREFIX, envelope.getNamespaceURI());
            envelope.setPrefix(SOAP_PREFIX);
            envelope.getBody().setPrefix(SOAP_PREFIX);
            SOAPHeader header = envelope.getHeader();
            if (header != null) {
                header.detachNode(); // prazan <Header> nije potreban
            }
            envelope.removeNamespaceDeclaration(oldPrefix);
        } catch (SOAPException e) {
            throw new SoapMessageCreationException("Ne mogu postaviti soap: prefiks", e);
        }
        return message;
    }

    /** Dolazna poruka: preskoči prazne znakove na početku pa parsiraj normalno. */
    @Override
    public SaajSoapMessage createWebServiceMessage(InputStream inputStream) throws IOException {
        byte[] bytes = inputStream.readAllBytes();
        int start = 0;
        while (start < bytes.length && Character.isWhitespace(bytes[start])) {
            start++;
        }
        return super.createWebServiceMessage(new ByteArrayInputStream(bytes, start, bytes.length - start));
    }
}
