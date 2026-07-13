package hr.vviskov.wifiadmin.platform;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import hr.vviskov.wifiadmin.config.PlatformProperties;
import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.CpeNotFoundException;
import hr.vviskov.wifiadmin.domain.exception.PlatformException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingXPath;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WifiPlatformClientWireMockTest {

    @RegisterExtension
    static WireMockExtension wm = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private WifiPlatformAdapter adapter;

    @BeforeEach
    void setUp() {
        wm.resetAll();
        PlatformProperties props = new PlatformProperties(
                "http://localhost:" + wm.getPort() + "/platform",
                Duration.ofSeconds(2),
                Duration.ofSeconds(3),
                false);
        adapter = new WifiPlatformAdapter(
                WifiPlatformPortFactory.create(props),
                new PlatformMapper());
    }

    @Test
    void getCpeIdOverRealHttpReturnsMappedConfiguration() {
        wm.stubFor(post(urlEqualTo("/platform"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "text/xml; charset=utf-8")
                        .withBody(soapResponse("""
                                <tns:GetCpeIdResponse xmlns:tns="http://wifi-admin.local/platform/v1">
                                  <tns:configuration>
                                    <tns:cpeId>CPE_001</tns:cpeId>
                                    <tns:wifiBand>BAND_5_GHZ</tns:wifiBand>
                                    <tns:ssid>Office</tns:ssid>
                                    <tns:encryptionType>WPA2_PSK</tns:encryptionType>
                                    <tns:password>secret</tns:password>
                                  </tns:configuration>
                                </tns:GetCpeIdResponse>
                                """))));

        WifiConfiguration cfg = adapter.getConfiguration("CPE_001");

        assertThat(cfg.cpeId()).isEqualTo("CPE_001");
        assertThat(cfg.wifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(cfg.encryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(cfg.password()).isEqualTo("secret");

        wm.verify(postRequestedFor(urlEqualTo("/platform"))
                .withRequestBody(matchingXPath(
                        "//*[local-name()='GetCpeIdRequest']/*[local-name()='cpeId' and text()='CPE_001']")));
    }

    @Test
    void getCpeIdSoapFaultMapsToCpeNotFound() {
        wm.stubFor(post(urlEqualTo("/platform"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "text/xml; charset=utf-8")
                        .withBody(soapFault("tns:NotFound", "CPE not found"))));

        assertThatThrownBy(() -> adapter.getConfiguration("MISSING"))
                .isInstanceOf(CpeNotFoundException.class);
    }

    @Test
    void updateCpeIdOverRealHttpSendsExpectedEnvelope() {
        wm.stubFor(post(urlEqualTo("/platform"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "text/xml; charset=utf-8")
                        .withBody(soapResponse("""
                                <tns:UpdateCpeIdResponse xmlns:tns="http://wifi-admin.local/platform/v1">
                                  <tns:configuration>
                                    <tns:cpeId>CPE_007</tns:cpeId>
                                    <tns:wifiBand>BAND_2_4_GHZ</tns:wifiBand>
                                    <tns:ssid>Guest</tns:ssid>
                                    <tns:encryptionType>WPA3_SAE</tns:encryptionType>
                                    <tns:password>new-secret</tns:password>
                                  </tns:configuration>
                                </tns:UpdateCpeIdResponse>
                                """))));

        WifiConfiguration input = new WifiConfiguration(
                "CPE_007", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.WPA3_SAE, "new-secret");
        WifiConfiguration result = adapter.updateConfiguration(input);

        assertThat(result.encryptionType()).isEqualTo(EncryptionType.WPA3_SAE);
        wm.verify(postRequestedFor(urlEqualTo("/platform"))
                .withRequestBody(matchingXPath(
                        "//*[local-name()='UpdateCpeIdRequest']"
                                + "/*[local-name()='configuration']"
                                + "/*[local-name()='encryptionType' and text()='WPA3_SAE']")));
    }

    @Test
    void transportTimeoutMapsToPlatformException() {
        wm.stubFor(post(urlEqualTo("/platform"))
                .willReturn(aResponse()
                        .withFixedDelay(5000)
                        .withHeader("Content-Type", "text/xml; charset=utf-8")
                        .withBody(soapResponse("<tns:GetCpeIdResponse xmlns:tns=\"http://wifi-admin.local/platform/v1\"/>"))));

        assertThatThrownBy(() -> adapter.getConfiguration("CPE_001"))
                .isInstanceOf(PlatformException.class);
    }

    private static String soapResponse(String bodyContent) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body>
                %s
                  </soap:Body>
                </soap:Envelope>
                """.formatted(bodyContent);
    }

    private static String soapFault(String code, String message) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:tns="http://wifi-admin.local/platform/v1">
                  <soap:Body>
                    <soap:Fault>
                      <faultcode>%s</faultcode>
                      <faultstring>%s</faultstring>
                    </soap:Fault>
                  </soap:Body>
                </soap:Envelope>
                """.formatted(code, message);
    }
}
