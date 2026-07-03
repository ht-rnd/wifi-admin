package hr.ht.wifi_admin.web;

import hr.ht.wifi_admin.AbstractIntegrationTest;
import hr.ht.wifi_admin.dto.WifiParameterRequest;
import hr.ht.wifi_admin.entity.WifiConfigurationEntity;
import hr.ht.wifi_admin.enumeration.Encryption;
import hr.ht.wifi_admin.enumeration.WifiBand;
import hr.ht.wifi_admin.repository.WifiConfigurationRepository;
import hr.ht.wifi_admin.service.PasswordEncryptionService;
import hr.ht.wifi_admin.service.WifiParameterSoapService;
import hr.ht.wifi_admin.soap.gen.EncryptionType;
import hr.ht.wifi_admin.soap.gen.WifiBandType;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WifiParameterControllerTest extends AbstractIntegrationTest {

    private static final String CPE_ID = "CPE_001";
    private static final WifiBand SEED_WIFI_BAND = WifiBand.BAND_2_4_GHZ;
    private static final String SEED_SSID = "Office-2G";
    private static final Encryption SEED_ENCRYPTION = Encryption.WPA2_PSK;
    private static final String SEED_PASSWORD = "seed-wifi-01";
    private static final WifiBand UPDATED_WIFI_BAND = WifiBand.BAND_5_GHZ;
    private static final String UPDATED_SSID = "Office-2G-Updated";
    private static final Encryption UPDATED_ENCRYPTION = Encryption.WPA2_PSK;
    private static final String UPDATED_PASSWORD = "new-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WifiConfigurationRepository wifiConfigurationRepository;

    @Autowired
    private WifiParameterSoapService wifiParameterSoapService;

    @Autowired
    private PasswordEncryptionService passwordEncryptionService;

    @Test
    @Order(1)
    void getWifiParameter_whenCpeExists_returns200WithConfiguration() throws Exception {
        mockMvc.perform(get("/wifi-parameter/{cpeId}", CPE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value(CPE_ID))
                .andExpect(jsonPath("$.wifiBand").value(SEED_WIFI_BAND.name()))
                .andExpect(jsonPath("$.ssid").value(SEED_SSID))
                .andExpect(jsonPath("$.encryptionType").value(SEED_ENCRYPTION.name()))
                .andExpect(jsonPath("$.password").value(SEED_PASSWORD));
    }

    @Test
    @Order(2)
    void getWifiParameter_whenCpeDoesNotExist_returns404() throws Exception {
        mockMvc.perform(get("/wifi-parameter/{cpeId}", "CPE_999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NotFound"));
    }

    @Test
    @Order(3)
    void putWifiParameter_whenSsidIsInvalid_returns400() throws Exception {
        WifiParameterRequest request = new WifiParameterRequest(
                CPE_ID, SEED_WIFI_BAND, "", SEED_ENCRYPTION, "password");

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BadRequest"));
    }

    @Test
    @Order(4)
    void putWifiParameter_whenCpeDoesNotExistOnPlatform_returns404() throws Exception {
        WifiParameterRequest request = new WifiParameterRequest(
                "CPE_999", WifiBand.BAND_2_4_GHZ, "Unknown-Net", Encryption.OPEN, null);

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NotFound"));
    }

    @Test
    @Order(5)
    void putWifiParameter_whenCpeExists_updatesAndReturns200() throws Exception {
        WifiParameterRequest request = new WifiParameterRequest(
                CPE_ID, UPDATED_WIFI_BAND, UPDATED_SSID, UPDATED_ENCRYPTION, UPDATED_PASSWORD);

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value(CPE_ID))
                .andExpect(jsonPath("$.wifiBand").value(UPDATED_WIFI_BAND.name()))
                .andExpect(jsonPath("$.ssid").value(UPDATED_SSID))
                .andExpect(jsonPath("$.encryptionType").value(UPDATED_ENCRYPTION.name()))
                .andExpect(jsonPath("$.password").value(UPDATED_PASSWORD));

        WifiConfigurationEntity dbEntity = wifiConfigurationRepository.findByCpeId(CPE_ID).orElseThrow();
        assertThat(dbEntity.getWifiBand()).isEqualTo(UPDATED_WIFI_BAND);
        assertThat(dbEntity.getSsid()).isEqualTo(UPDATED_SSID);
        assertThat(dbEntity.getEncryptionType()).isEqualTo(UPDATED_ENCRYPTION);
        assertThat(passwordEncryptionService.decrypt(dbEntity.getPassword())).isEqualTo(UPDATED_PASSWORD);

        WifiConfigurationType soapConfiguration = wifiParameterSoapService.getParameters(CPE_ID);
        assertThat(soapConfiguration.getWifiBand()).isEqualTo(WifiBandType.valueOf(UPDATED_WIFI_BAND.name()));
        assertThat(soapConfiguration.getSsid()).isEqualTo(UPDATED_SSID);
        assertThat(soapConfiguration.getEncryptionType()).isEqualTo(EncryptionType.fromValue(UPDATED_ENCRYPTION.name()));
        assertThat(soapConfiguration.getPassword()).isEqualTo(UPDATED_PASSWORD);
    }
}