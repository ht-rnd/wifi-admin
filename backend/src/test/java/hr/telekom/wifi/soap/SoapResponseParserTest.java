package hr.telekom.wifi.soap;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SoapResponseParserTest {

    private final SoapResponseParser parser = new SoapResponseParser();

    @Test
    void parsesConfigurationResponse() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
                  <soap:Body>
                    <tns:GetCpeIdResponse>
                      <tns:configuration>
                        <tns:cpeId>CPE_001</tns:cpeId>
                        <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
                        <tns:ssid>Office-2G</tns:ssid>
                        <tns:encryptionType>WPA2_PSK</tns:encryptionType>
                        <tns:password>seed-wifi-01</tns:password>
                      </tns:configuration>
                    </tns:GetCpeIdResponse>
                  </soap:Body>
                </soap:Envelope>
                """;

        WifiConfiguration config = parser.parseConfiguration(xml, "CPE_001");

        assertThat(config).isEqualTo(new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01"));
    }

    @Test
    void parsesOpenNetworkWithoutPasswordOrEncryption() {
        String xml = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://wifi-admin.local/platform/v1">
                  <soap:Body><tns:GetCpeIdResponse><tns:configuration>
                    <tns:cpeId>CPE_003</tns:cpeId>
                    <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
                    <tns:ssid>Guest-2G</tns:ssid>
                  </tns:configuration></tns:GetCpeIdResponse></soap:Body>
                </soap:Envelope>
                """;

        WifiConfiguration config = parser.parseConfiguration(xml, "CPE_003");

        assertThat(config.encryptionType()).isEqualTo(EncryptionType.OPEN);
        assertThat(config.password()).isNull();
    }

    @Test
    void toleratesArbitraryResponsePrefixes() {
        String xml = """
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ns2="http://wifi-admin.local/platform/v1">
                  <SOAP-ENV:Body><ns2:GetCpeIdResponse><ns2:configuration>
                    <ns2:cpeId>CPE_002</ns2:cpeId>
                    <ns2:wifiBand>BAND_5_GHZ</ns2:wifiBand>
                    <ns2:ssid>Office-5G</ns2:ssid>
                    <ns2:encryptionType>WPA2_PSK</ns2:encryptionType>
                    <ns2:password>pw</ns2:password>
                  </ns2:configuration></ns2:GetCpeIdResponse></SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """;

        WifiConfiguration config = parser.parseConfiguration(xml, "CPE_002");

        assertThat(config.wifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(config.cpeId()).isEqualTo("CPE_002");
    }

    @Test
    void toleratesLeadingWhitespaceBeforeXmlDeclaration() {
        String xml = "\n\n<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:tns=\"http://wifi-admin.local/platform/v1\">"
                + "<soap:Body><tns:UpdateCpeIdResponse><tns:configuration>"
                + "<tns:cpeId>CPE_005</tns:cpeId><tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>"
                + "<tns:ssid>Test5</tns:ssid><tns:encryptionType>WPA2_PSK</tns:encryptionType>"
                + "<tns:password>pw</tns:password>"
                + "</tns:configuration></tns:UpdateCpeIdResponse></soap:Body></soap:Envelope>";

        WifiConfiguration config = parser.parseConfiguration(xml, "CPE_005");

        assertThat(config.ssid()).isEqualTo("Test5");
    }

    @Test
    void mapsNotFoundFaultToCpeNotFound() {
        String xml = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body><soap:Fault>
                    <faultcode>tns:NotFound</faultcode>
                    <faultstring>CPE not found</faultstring>
                  </soap:Fault></soap:Body>
                </soap:Envelope>
                """;

        assertThatThrownBy(() -> parser.parseConfiguration(xml, "NOPE"))
                .isInstanceOf(CpeNotFoundException.class);
    }

    @Test
    void mapsOtherFaultToCommunicationException() {
        String xml = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body><soap:Fault>
                    <faultcode>soap:Client</faultcode>
                    <faultstring>Unknown SOAPAction</faultstring>
                  </soap:Fault></soap:Body>
                </soap:Envelope>
                """;

        assertThatThrownBy(() -> parser.parseConfiguration(xml, "CPE_001"))
                .isInstanceOf(PlatformCommunicationException.class);
    }

    @Test
    void rejectsGarbageResponse() {
        assertThatThrownBy(() -> parser.parseConfiguration("not xml at all", "CPE_001"))
                .isInstanceOf(PlatformCommunicationException.class);
    }
}
