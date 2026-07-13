package hr.telekom.wifi.soap;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SoapEnvelopeBuilderTest {

    private final SoapEnvelopeBuilder builder = new SoapEnvelopeBuilder();

    @Test
    void buildsGetRequestWithSoapAndTnsPrefixes() {
        String xml = builder.getCpeIdRequest("CPE_001");
        assertThat(xml).contains("<soap:Envelope");
        assertThat(xml).contains("<tns:GetCpeIdRequest>");
        assertThat(xml).contains("<tns:cpeId>CPE_001</tns:cpeId>");
    }

    @Test
    void buildsUpdateRequestWithAllFields() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office-5G", EncryptionType.WPA2_PSK, "pw");
        String xml = builder.updateCpeIdRequest(config);
        assertThat(xml).contains("<tns:UpdateCpeIdRequest>");
        assertThat(xml).contains("<tns:wifiBand>BAND_5_GHZ</tns:wifiBand>");
        assertThat(xml).contains("<tns:encryptionType>WPA2_PSK</tns:encryptionType>");
        assertThat(xml).contains("<tns:password>pw</tns:password>");
    }

    @Test
    void omitsPasswordElementForOpenNetwork() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_003", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);
        String xml = builder.updateCpeIdRequest(config);
        assertThat(xml).doesNotContain("<tns:password>");
        assertThat(xml).contains("<tns:encryptionType>OPEN</tns:encryptionType>");
    }

    @Test
    void escapesSpecialCharacters() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "A&B<C>", EncryptionType.WPA2_PSK, "p\"w");
        String xml = builder.updateCpeIdRequest(config);
        assertThat(xml).contains("A&amp;B&lt;C&gt;");
        assertThat(xml).contains("p&quot;w");
    }
}
