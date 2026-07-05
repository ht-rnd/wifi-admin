package hr.telekom.wifi_admin.infrastructure.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

@Testcontainers
@SpringBootTest(properties = {
        "wifi.sync.enabled=false",
        "wifi.sync.run-on-startup=false"
})
class SpringWsWifiPlatformClientContainerTest {

    private static final int MOCKOON_PORT = 3000;
    private static final Path MOCKOON_ENVIRONMENT = Path.of("..", "mockoon", "platform-mock.json");

    @Container
    static final GenericContainer<?> mockoon = new GenericContainer<>("mockoon/cli:9.2.0")
            .withExposedPorts(MOCKOON_PORT)
            .withCopyFileToContainer(
                    MountableFile.forHostPath(MOCKOON_ENVIRONMENT.toAbsolutePath()),
                    "/data/platform-mock.json"
            )
            .withCommand(
                    "--data", "/data/platform-mock.json",
                    "--port", String.valueOf(MOCKOON_PORT),
                    "--hostname", "0.0.0.0"
            );

    @Autowired
    private WifiPlatformClient client;

    @DynamicPropertySource
    static void registerMockoonProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "wifi.platform.url",
                () -> "http://" + mockoon.getHost() + ":" + mockoon.getMappedPort(MOCKOON_PORT) + "/platform"
        );
    }

    @Test
    void getByCpeIdUsesRealSoapClientAndParsesMockoonResponse() {
        WifiConfiguration configuration = client.getByCpeId("CPE_002");

        assertThat(configuration.cpeId()).isEqualTo("CPE_002");
        assertThat(configuration.wifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(configuration.ssid()).isEqualTo("Office-5G");
        assertThat(configuration.encryptionType()).isEqualTo(EncryptionType.WPA2_PSK);
        assertThat(configuration.password()).isEqualTo("seed-wifi-02");
    }

    @Test
    void updateUsesRealSoapClientAndParsesConfirmedMockoonResponse() {
        WifiConfiguration update = new WifiConfiguration(
                "CPE_001",
                WifiBand.BAND_2_4_GHZ,
                "Container-SOAP-Wifi",
                EncryptionType.WPA2_PSK,
                "container-password"
        );

        WifiConfiguration confirmed = client.update(update);

        assertThat(confirmed).isEqualTo(update);
    }

    @Test
    void soapFaultFromMockoonIsMappedToCpeNotFoundException() {
        assertThatThrownBy(() -> client.getByCpeId("CPE_999"))
                .isInstanceOf(CpeNotFoundException.class);
    }
}
