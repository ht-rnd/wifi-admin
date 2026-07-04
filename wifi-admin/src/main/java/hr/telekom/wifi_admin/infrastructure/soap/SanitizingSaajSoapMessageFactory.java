package hr.telekom.wifi_admin.infrastructure.soap;
// Paket oznacava SOAP infrastructure sloj.

import java.io.ByteArrayInputStream;
// ByteArrayInputStream pravi novi InputStream iz prociscenih bajtova.
import java.io.IOException;
// IOException je checked exception koji Spring-WS message factory metoda moze baciti.
import java.io.InputStream;
// InputStream predstavlja raw HTTP response body koji dolazi iz Mockoon SOAP platforme.
import java.nio.charset.StandardCharsets;
// StandardCharsets daje stabilan UTF-8 charset bez string typo gresaka.
import org.springframework.ws.soap.saaj.SaajSoapMessage;
// SaajSoapMessage je konkretna Spring-WS SOAP poruka koju SaajSoapMessageFactory vraca.
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
// SaajSoapMessageFactory je standardni Spring-WS factory koji pravi SAAJ SOAP poruke.

public class SanitizingSaajSoapMessageFactory extends SaajSoapMessageFactory {
    // Custom message factory koji cisti Mockoon odgovor prije SAAJ parsiranja.

    @Override
    // Override standardne Spring-WS metode za pravljenje SOAP poruke iz HTTP response stream-a.
    public SaajSoapMessage createWebServiceMessage(InputStream inputStream) throws IOException {
        // Metoda prima raw response body i vraca parsiranu SOAP poruku.
        byte[] originalBody = inputStream.readAllBytes();
        // Cita kompletan response body iz Mockoon-a u memoriju.
        byte[] sanitizedBody = sanitizeBeforeXml(originalBody);
        // Uklanja karaktere koji se pojave prije XML pocetka.
        return super.createWebServiceMessage(new ByteArrayInputStream(sanitizedBody));
        // Prepusta standardnom SAAJ parseru da parsira vec ociscen XML.
    }
    // Zatvara createWebServiceMessage metodu.

    private byte[] sanitizeBeforeXml(byte[] originalBody) {
        // Pomocna metoda koja uklanja tekst prije prvog XML taga.
        String responseBody = new String(originalBody, StandardCharsets.UTF_8);
        // Pretvara SOAP response u String jer je Mockoon response tekstualni UTF-8 XML.
        int xmlStart = responseBody.indexOf('<');
        // Nalazi prvi XML tag, npr. <?xml ili <soap:Envelope.
        if (xmlStart <= 0) {
            // Ako XML pocinje odmah ili ga nema, nema sta da se skida.
            return originalBody;
            // Vraca originalne bajtove bez promjene.
        }
        // Zatvara if blok.
        return responseBody.substring(xmlStart).getBytes(StandardCharsets.UTF_8);
        // Vraca samo dio od prvog XML taga do kraja response-a.
    }
    // Zatvara sanitizeBeforeXml metodu.
}
// Zatvara SanitizingSaajSoapMessageFactory klasu.
