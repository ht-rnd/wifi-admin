package hr.ht.wifiadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.ErrorBody;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.persistence.WifiConfigurationEntity;
import hr.ht.wifiadmin.persistence.WifiConfigurationRepository;
import hr.ht.wifiadmin.sync.SyncResult;
import hr.ht.wifiadmin.sync.WifiSyncService;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * End-to-end test: REST → naša aplikacija → SOAP → pravi Mockoon mock (docker compose up -d).
 * Baza je H2 u memoriji (profil test). Ako mock ne radi na localhost:8080, test se preskače (ne pada).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class PlatformMockIntegrationTest {

    @Autowired
    private TestRestTemplate anonymous;

    /** Klijent s HTTP Basic korisnikom iz application-test.yml. */
    private TestRestTemplate rest;

    @Autowired
    private WifiConfigurationRepository repository;

    @Autowired
    private WifiSyncService syncService;

    @BeforeAll
    static void requireRunningMock() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", 8080), 500);
        } catch (Exception e) {
            assumeTrue(false, "Mock platforme ne radi na localhost:8080 (docker compose up -d) - preskačem");
        }
    }

    @BeforeEach
    void authenticate() {
        rest = anonymous.withBasicAuth("test", "test-lozinka");
    }

    @Test
    void healthIsPublicButDetailsNeedLogin() {
        ResponseEntity<String> anonymousHealth = anonymous.getForEntity("/actuator/health", String.class);
        ResponseEntity<String> detailedHealth = rest.getForEntity("/actuator/health", String.class);

        assertThat(anonymousHealth.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(anonymousHealth.getBody()).contains("\"status\":\"UP\"").doesNotContain("platform");
        assertThat(detailedHealth.getBody()).contains("\"platform\":{\"status\":\"UP\"", "\"db\":{\"status\":\"UP\"");
    }

    @Test
    void requestWithoutCredentialsIsRejected() {
        ResponseEntity<ErrorBody> response = anonymous.getForEntity("/wifi-parameter/CPE_004", ErrorBody.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().code()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void getExistingCpe() {
        ResponseEntity<WifiConfigurationDto> response =
                rest.getForEntity("/wifi-parameter/CPE_004", WifiConfigurationDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().cpeId()).isEqualTo("CPE_004");
        assertThat(response.getBody().ssid()).isNotBlank();
    }

    @Test
    void syncRestoresStaleDatabaseRecordAndRemovesUnknownCpe() {
        WifiConfigurationDto onPlatform = rest.getForObject("/wifi-parameter/CPE_007", WifiConfigurationDto.class);
        Instant longAgo = Instant.parse("2000-01-01T00:00:00Z");
        repository.save(WifiConfigurationEntity.from(new WifiConfigurationDto(
                "CPE_007", onPlatform.wifiBand(), "Zastarjelo", onPlatform.encryptionType(), onPlatform.password()),
                longAgo));
        repository.save(WifiConfigurationEntity.from(new WifiConfigurationDto(
                "CPE_NE_POSTOJI", WifiBand.BAND_5_GHZ, "x", EncryptionType.OPEN, null), longAgo));

        SyncResult result = syncService.syncLeastRecentlySynced(2);

        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.removed()).isEqualTo(1);
        assertThat(repository.findById("CPE_007").orElseThrow().toDto()).isEqualTo(onPlatform);
        assertThat(repository.existsById("CPE_NE_POSTOJI")).isFalse();
    }

    @Test
    void firstGetStoresConfigurationInDatabase() {
        repository.deleteById("CPE_005");

        WifiConfigurationDto fromApi = rest.getForObject("/wifi-parameter/CPE_005", WifiConfigurationDto.class);

        assertThat(repository.findById("CPE_005")).get()
                .extracting(WifiConfigurationEntity::toDto)
                .isEqualTo(fromApi);
    }

    @Test
    void getUnknownCpeReturns404() {
        ResponseEntity<ErrorBody> response = rest.getForEntity("/wifi-parameter/CPE_999", ErrorBody.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo("CPE_NOT_FOUND");
    }

    @Test
    void updateIsVisibleOnNextGetAndCanBeReverted() {
        WifiConfigurationDto original = rest.getForObject("/wifi-parameter/CPE_012", WifiConfigurationDto.class);
        WifiConfigurationDto changed = new WifiConfigurationDto(
                "CPE_012", WifiBand.BAND_5_GHZ, "IT-test", EncryptionType.WPA2_PSK, "integracijski-test");

        try {
            ResponseEntity<WifiConfigurationDto> put = rest.exchange(
                    "/wifi-parameter", HttpMethod.PUT, new HttpEntity<>(changed), WifiConfigurationDto.class);
            assertThat(put.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(put.getBody()).isEqualTo(changed);

            assertThat(rest.getForObject("/wifi-parameter/CPE_012", WifiConfigurationDto.class)).isEqualTo(changed);
        } finally {
            rest.exchange("/wifi-parameter", HttpMethod.PUT, new HttpEntity<>(original), WifiConfigurationDto.class);
        }
    }

    @Test
    void updateUnknownCpeReturns404() {
        WifiConfigurationDto unknown = new WifiConfigurationDto(
                "CPE_999", WifiBand.BAND_5_GHZ, "x", EncryptionType.OPEN, null);

        ResponseEntity<ErrorBody> response =
                rest.exchange("/wifi-parameter", HttpMethod.PUT, new HttpEntity<>(unknown), ErrorBody.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
