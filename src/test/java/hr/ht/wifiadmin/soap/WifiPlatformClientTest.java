package hr.ht.wifiadmin.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.ws.test.client.RequestMatchers.connectionTo;
import static org.springframework.ws.test.client.ResponseCreators.withException;
import static org.springframework.ws.test.client.ResponseCreators.withPayload;
import static org.springframework.ws.test.client.ResponseCreators.withSoapEnvelope;

import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.soap.generated.EncryptionType;
import hr.ht.wifiadmin.soap.generated.WifiBandType;
import hr.ht.wifiadmin.soap.generated.WifiConfigurationType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.xml.transform.Source;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.test.client.MockWebServiceServer;
import org.springframework.ws.test.client.RequestMatcher;
import org.springframework.xml.transform.StringSource;

/**
 * SOAP klijent bez pravog mocka: Spring WS {@link MockWebServiceServer} glumi platformu.
 * Provjerava se točan oblik odlaznog XML-a (prefiksi, namespace, SOAPAction) i mapiranje grešaka.
 */
class WifiPlatformClientTest {

    private static final String URL = "http://localhost:8080/platform";
    private static final String NS = "http://wifi-admin.local/platform/v1";

    private MockWebServiceServer server;
    private WifiPlatformClient client;

    @BeforeEach
    void setUp() throws Exception {
        SoapConfig config = new SoapConfig();
        Jaxb2Marshaller marshaller = config.platformMarshaller();
        marshaller.afterPropertiesSet();
        PlatformSoapMessageFactory messageFactory = config.platformMessageFactory();
        messageFactory.afterPropertiesSet();
        WebServiceTemplate template = config.platformWebServiceTemplate(marshaller, messageFactory,
                new PlatformProperties(URL, Duration.ofSeconds(1), Duration.ofSeconds(1)));

        server = MockWebServiceServer.createServer(template);
        client = new WifiPlatformClient(template);
    }

    @AfterEach
    void verifyServer() {
        server.verify();
    }

    @Test
    void getSendsRequestInFormatExpectedByPlatform() {
        server.expect(connectionTo(URL))
                .andExpect(soapAction(WifiPlatformClient.SOAP_ACTION_GET))
                .andExpect(xmlContains(
                        "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>",
                        "<tns:GetCpeIdRequest xmlns:tns=\"" + NS + "\"><tns:cpeId>CPE_001</tns:cpeId></tns:GetCpeIdRequest>"))
                .andRespond(withPayload(configurationPayload("GetCpeIdResponse", "WPA2_PSK", "seed-wifi-01")));

        WifiConfigurationType result = client.getConfiguration("CPE_001");

        assertThat(result.getCpeId()).isEqualTo("CPE_001");
        assertThat(result.getWifiBand()).isEqualTo(WifiBandType.BAND_2_4_GHZ);
        assertThat(result.getSsid()).isEqualTo("Office-2G");
        assertThat(result.getEncryptionType()).isEqualTo(EncryptionType.WPA_2_PSK);
        assertThat(result.getPassword()).isEqualTo("seed-wifi-01");
    }

    @Test
    void updateSendsWholeConfiguration() {
        server.expect(connectionTo(URL))
                .andExpect(soapAction(WifiPlatformClient.SOAP_ACTION_UPDATE))
                .andExpect(xmlContains(
                        "<tns:UpdateCpeIdRequest xmlns:tns=\"" + NS + "\"><tns:configuration><tns:cpeId>CPE_001</tns:cpeId>"
                                + "<tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand><tns:ssid>Office-2G</tns:ssid>"
                                + "<tns:encryptionType>WPA2_PSK</tns:encryptionType>"
                                + "<tns:password>nova-lozinka</tns:password></tns:configuration></tns:UpdateCpeIdRequest>"))
                .andRespond(withPayload(configurationPayload("UpdateCpeIdResponse", "WPA2_PSK", "nova-lozinka")));

        WifiConfigurationType request = new WifiConfigurationType();
        request.setCpeId("CPE_001");
        request.setWifiBand(WifiBandType.BAND_2_4_GHZ);
        request.setSsid("Office-2G");
        request.setEncryptionType(EncryptionType.WPA_2_PSK);
        request.setPassword("nova-lozinka");

        assertThat(client.updateConfiguration(request).getPassword()).isEqualTo("nova-lozinka");
    }

    @Test
    void notFoundFaultMapsToCpeNotFound() {
        // točno ono što vraća mock: fault s nedeklariranim prefiksom tns u faultcode
        server.expect(connectionTo(URL)).andRespond(withSoapEnvelope(new StringSource("""
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body>
                    <soap:Fault>
                      <faultcode>tns:NotFound</faultcode>
                      <faultstring>CPE not found</faultstring>
                    </soap:Fault>
                  </soap:Body>
                </soap:Envelope>""")));

        assertThatThrownBy(() -> client.getConfiguration("CPE_999"))
                .isInstanceOf(CpeNotFoundException.class)
                .hasMessageContaining("CPE_999");
    }

    @Test
    void otherFaultMapsToPlatformFault() {
        server.expect(connectionTo(URL)).andRespond(withSoapEnvelope(new StringSource("""
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body>
                    <soap:Fault>
                      <faultcode>soap:Server</faultcode>
                      <faultstring>Internal platform error</faultstring>
                    </soap:Fault>
                  </soap:Body>
                </soap:Envelope>""")));

        assertThatThrownBy(() -> client.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("Internal platform error");
    }

    @Test
    void timeoutMapsToPlatformException() {
        server.expect(connectionTo(URL)).andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> client.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformException.class)
                .hasMessageContaining("nije dostupna");
    }

    private static Source configurationPayload(String root, String encryption, String password) {
        return new StringSource("""
                <tns:%s xmlns:tns="%s">
                  <tns:configuration>
                    <tns:cpeId>CPE_001</tns:cpeId>
                    <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
                    <tns:ssid>Office-2G</tns:ssid>
                    <tns:encryptionType>%s</tns:encryptionType>
                    <tns:password>%s</tns:password>
                  </tns:configuration>
                </tns:%s>""".formatted(root, NS, encryption, password, root));
    }

    private static RequestMatcher soapAction(String expected) {
        return (uri, message) -> assertThat(((SoapMessage) message).getSoapAction()).isEqualTo("\"" + expected + "\"");
    }

    private static RequestMatcher xmlContains(String... fragments) {
        return (uri, message) -> {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try {
                message.writeTo(out);
            } catch (IOException e) {
                throw new AssertionError(e);
            }
            String xml = out.toString(StandardCharsets.UTF_8);
            assertThat(xml).contains(fragments);
        };
    }
}
