package hr.telekom.wifi_admin.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.telekom.wifi_admin.application.exception.CpeNotFoundException;
import hr.telekom.wifi_admin.application.port.WifiPlatformPort;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import hr.telekom.wifi_admin.infrastructure.persistence.WifiAuditLogRepository;
import hr.telekom.wifi_admin.infrastructure.persistence.WifiConfigurationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "wifi.sync.enabled=false",
        "wifi.sync.run-on-startup=false"
})
class WifiParameterIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WifiConfigurationRepository configurationRepository;

    @Autowired
    private WifiAuditLogRepository auditLogRepository;

    @DynamicPropertySource
    static void registerPostgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
    }

    @BeforeEach
    void cleanTestData() {
        auditLogRepository.deleteAll();
        configurationRepository.deleteById("CPE_IT_001");
        configurationRepository.deleteById("CPE_IT_FALLBACK");
    }

    @Test
    void putValidSecureConfigurationUpdatesPlatformAndPersistsConfirmedConfiguration() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_IT_001",
                                  "wifiBand": "BAND_2_4_GHZ",
                                  "ssid": "Integration-Wifi",
                                  "encryptionType": "WPA2_PSK",
                                  "password": "integration-password"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_IT_001"))
                .andExpect(jsonPath("$.ssid").value("Integration-Wifi"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"));

        assertThat(configurationRepository.findById("CPE_IT_001"))
                .isPresent()
                .get()
                .satisfies(entity -> {
                    assertThat(entity.getSsid()).isEqualTo("Integration-Wifi");
                    assertThat(entity.getPassword()).isEqualTo("integration-password");
                });
        assertThat(auditLogRepository.count()).isEqualTo(1);
    }

    @Test
    void putSecureConfigurationWithoutPasswordReturnsValidationError() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_IT_001",
                                  "wifiBand": "BAND_2_4_GHZ",
                                  "ssid": "Missing-Password",
                                  "encryptionType": "WPA2_PSK"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        assertThat(configurationRepository.findById("CPE_IT_001")).isEmpty();
    }

    @Test
    void getUnknownLocalCpeLoadsFromPlatformAndCachesResult() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_IT_FALLBACK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_IT_FALLBACK"))
                .andExpect(jsonPath("$.ssid").value("Fallback-From-Platform"));

        assertThat(configurationRepository.findById("CPE_IT_FALLBACK"))
                .isPresent()
                .get()
                .satisfies(entity -> assertThat(entity.getSsid()).isEqualTo("Fallback-From-Platform"));
    }

    @Test
    void getUnknownPlatformCpeReturnsNotFound() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_IT_UNKNOWN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CPE_NOT_FOUND"));
    }

    @TestConfiguration
    static class FakePlatformConfig {

        @Bean
        @Primary
        WifiPlatformPort wifiPlatformPort() {
            return new WifiPlatformPort() {
                @Override
                public WifiConfiguration getByCpeId(String cpeId) {
                    if ("CPE_IT_FALLBACK".equals(cpeId)) {
                        return new WifiConfiguration(
                                cpeId,
                                WifiBand.BAND_5_GHZ,
                                "Fallback-From-Platform",
                                EncryptionType.WPA3_SAE,
                                "platform-password"
                        );
                    }
                    throw new CpeNotFoundException("CPE not found");
                }

                @Override
                public WifiConfiguration update(WifiConfiguration configuration) {
                    return configuration;
                }
            };
        }
    }
}
