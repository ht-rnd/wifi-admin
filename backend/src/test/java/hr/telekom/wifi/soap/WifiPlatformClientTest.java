package hr.telekom.wifi.soap;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

class WifiPlatformClientTest {

    private static final String URL = "http://platform/platform";

    private MockRestServiceServer server;
    private WifiPlatformClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.baseUrl(URL).build();
        client = new WifiPlatformClient(restClient, new SoapEnvelopeBuilder(), new SoapResponseParser());
    }

    @Test
    void getConfigurationSendsSoapActionAndParsesResponse() {
        server.expect(requestTo(URL))
                .andExpect(method(POST))
                .andExpect(header("SOAPAction", "\"" + SoapEnvelopeBuilder.SOAPACTION_GET + "\""))
                .andRespond(withSuccess(getResponse(), MediaType.TEXT_XML));

        WifiConfiguration config = client.getConfiguration("CPE_001");

        assertThat(config).isEqualTo(new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01"));
        server.verify();
    }

    @Test
    void notFoundFaultBecomesCpeNotFound() {
        server.expect(requestTo(URL))
                .andRespond(withSuccess(notFoundFault(), MediaType.TEXT_XML));

        assertThatThrownBy(() -> client.getConfiguration("NOPE"))
                .isInstanceOf(CpeNotFoundException.class);
    }

    @Test
    void http500WithFaultBecomesCommunicationException() {
        server.expect(requestTo(URL))
                .andRespond(withStatus(INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.TEXT_XML)
                        .body(clientFault()));

        assertThatThrownBy(() -> client.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformCommunicationException.class);
    }

    private static String getResponse() {
        return """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
                  <soap:Body><tns:GetCpeIdResponse><tns:configuration>
                    <tns:cpeId>CPE_001</tns:cpeId>
                    <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
                    <tns:ssid>Office-2G</tns:ssid>
                    <tns:encryptionType>WPA2_PSK</tns:encryptionType>
                    <tns:password>seed-wifi-01</tns:password>
                  </tns:configuration></tns:GetCpeIdResponse></soap:Body>
                </soap:Envelope>
                """;
    }

    private static String notFoundFault() {
        return """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body><soap:Fault>
                    <faultcode>tns:NotFound</faultcode><faultstring>CPE not found</faultstring>
                  </soap:Fault></soap:Body>
                </soap:Envelope>
                """;
    }

    private static String clientFault() {
        return """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body><soap:Fault>
                    <faultcode>soap:Client</faultcode><faultstring>Unknown SOAPAction</faultstring>
                  </soap:Fault></soap:Body>
                </soap:Envelope>
                """;
    }
}
