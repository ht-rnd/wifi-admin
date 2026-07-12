package com.luv2code.ht.wifiadmin.integration.controller;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.integration.IntegrationTest;
import com.luv2code.ht.wifiadmin.repository.WifiConfigurationRepository;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.service.CryptoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class WifiConfigurationControllerIT {

    private static final String AUTH_HEADER = "X-API-KEY";
    private static final String VALID_API_KEY = "super-secret-key-123";

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private WifiConfigurationRepository wifiConfigurationRepository;

    @Autowired
    private CryptoService cryptoService;

    @BeforeEach
    void setUp() {
        wifiConfigurationRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("GET /api/v1/wifi-parameter/CPE_001")
    void shouldSuccessfullyGetConfiguration() {
        String cpeId = "CPE_001";
        String rawPassword = "secret123";

        String encryptedPassword = cryptoService.encrypt(rawPassword);

        WifiConfiguration config = WifiConfiguration.builder()
                .cpeId(cpeId)
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("Test_SSID")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password(encryptedPassword)
                .build();

        wifiConfigurationRepository.save(config);

        webTestClient.get()
                .uri("/api/v1/wifi-parameter/{cpeId}", cpeId)
                .header(AUTH_HEADER, VALID_API_KEY)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody(WifiConfigurationDTO.class)
                .value(dto -> {
                    assertThat(dto.cpeId()).isEqualTo(cpeId);
                    assertThat(dto.password()).isEqualTo(rawPassword);
                });
    }

    @Test
    @DisplayName("PUT /api/v1/wifi-parameter")
    void shouldSuccessfullyUpdateViaRealMockoonContainer() {
        String cpeId = "CPE_001";

        WifiConfiguration initialConfig = WifiConfiguration.builder()
                .cpeId(cpeId)
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("Staro_Stanje_SSID")
                .encryptionType(EncryptionType.WPA2_PSK)
                .password("staro-enkriptirano-smece")
                .build();

        wifiConfigurationRepository.save(initialConfig);

        WifiConfigurationDTO inputDto = new WifiConfigurationDTO(
                cpeId, WifiBand.BAND_5_GHZ, "Mockoon_SSID", EncryptionType.WPA3_SAE, "new-raw-password"
        );

        webTestClient.put()
                .uri("/api/v1/wifi-parameter")
                .header(AUTH_HEADER, VALID_API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(inputDto)
                .exchange()
                .expectStatus().isOk()
                .expectBody(WifiConfigurationDTO.class)
                .consumeWith(result -> {
                    WifiConfigurationDTO responseDto = result.getResponseBody();
                    assertThat(responseDto).isNotNull();
                    assertThat(responseDto.cpeId()).isEqualTo(cpeId);
                });

        WifiConfiguration updatedDatabaseEntity = wifiConfigurationRepository.findByCpeId(cpeId).orElseThrow();

        assertThat(updatedDatabaseEntity.getWifiBand()).isEqualTo(WifiBand.BAND_5_GHZ);
        assertThat(updatedDatabaseEntity.getPassword()).isNotEqualTo("new-raw-password");
    }
}