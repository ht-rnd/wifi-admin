package hr.ht.rnd.wifiadmin.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.ws.test.client.RequestMatchers.xpath;
import static org.springframework.ws.test.client.ResponseCreators.withPayload;

import hr.ht.rnd.wifiadmin.api.EncryptionType;
import hr.ht.rnd.wifiadmin.api.WifiBand;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.test.client.MockWebServiceServer;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.xml.transform.StringSource;

class WifiPlatformClientTests {
    private MockWebServiceServer server;
    private WifiPlatformClient client;

    @BeforeEach
    void setUp() throws Exception {
        var marshaller = new Jaxb2Marshaller();
        marshaller.setPackagesToScan("hr.ht.rnd.wifiadmin.platform.soap.generated");
        marshaller.afterPropertiesSet();
        var template = new WebServiceTemplate(marshaller);
        template.setDefaultUri("http://localhost/platform");
        server = MockWebServiceServer.createServer(template);
        client = new WifiPlatformClient(template);
    }

    @Test
    void getUsesWsdlActionAndMapsSoapResponse() throws Exception {
        var namespaces = Map.of("p", "http://wifi-admin.local/platform/v1");
        server.expect((uri, message) -> assertThat(((SoapMessage) message).getSoapAction())
                        .isEqualTo("\"http://wifi-admin.local/platform/v1#getCpeID\""))
                .andExpect(xpath("//p:GetCpeIdRequest/p:cpeId", namespaces).evaluatesTo("CPE_001"))
                .andRespond(withPayload(new StringSource("""
                        <p:GetCpeIdResponse xmlns:p="http://wifi-admin.local/platform/v1">
                          <p:configuration>
                            <p:cpeId>CPE_001</p:cpeId><p:wifiBand>BAND_2_4_GHZ</p:wifiBand>
                            <p:ssid>Office</p:ssid><p:encryptionType>WPA2_PSK</p:encryptionType>
                            <p:password>secret123</p:password>
                          </p:configuration>
                        </p:GetCpeIdResponse>""")));

        var result = client.get("CPE_001");

        assertThat(result.cpeId()).isEqualTo("CPE_001");
        assertThat(result.wifiBand()).isEqualTo(WifiBand.BAND_2_4_GHZ);
        assertThat(result.encryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        server.verify();
    }
}
