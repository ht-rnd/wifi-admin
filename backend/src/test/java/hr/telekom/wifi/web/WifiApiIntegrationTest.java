package hr.telekom.wifi.web;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.soap.CpeNotFoundException;
import hr.telekom.wifi.soap.PlatformCommunicationException;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test of the REST layer (controller + validation + exception
 * handling + mapping + service) with only the SOAP client mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
class WifiApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    WifiPlatformClient platformClient;

    @Test
    void getReturnsConfiguration() throws Exception {
        when(platformClient.getConfiguration("CPE_001")).thenReturn(new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01"));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.ssid").value("Office-2G"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"));
    }

    @Test
    void getUnknownCpeReturns404() throws Exception {
        when(platformClient.getConfiguration("NOPE"))
                .thenThrow(new CpeNotFoundException("NOPE", "CPE not found"));

        mockMvc.perform(get("/wifi-parameter/NOPE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CPE_NOT_FOUND"));
    }

    @Test
    void getPlatformErrorReturns502() throws Exception {
        when(platformClient.getConfiguration("CPE_001"))
                .thenThrow(new PlatformCommunicationException("timeout"));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("PLATFORM_ERROR"));
    }

    @Test
    void putValidConfigurationReturnsConfirmed() throws Exception {
        when(platformClient.updateConfiguration(any())).thenAnswer(inv -> inv.getArgument(0));

        String body = """
                {"cpeId":"CPE_001","wifiBand":"BAND_2_4_GHZ","ssid":"New","encryptionType":"WPA2_PSK","password":"pw"}
                """;

        mockMvc.perform(put("/wifi-parameter").contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ssid").value("New"))
                .andExpect(jsonPath("$.password").value("pw"));
    }

    @Test
    void putPasswordProtectedWithoutPasswordReturns400() throws Exception {
        String body = """
                {"cpeId":"CPE_001","wifiBand":"BAND_2_4_GHZ","ssid":"New","encryptionType":"WPA2_PSK"}
                """;

        mockMvc.perform(put("/wifi-parameter").contentType("application/json").content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void putMissingRequiredFieldReturns400() throws Exception {
        String body = """
                {"cpeId":"CPE_001","encryptionType":"OPEN"}
                """;

        mockMvc.perform(put("/wifi-parameter").contentType("application/json").content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void putUnknownCpeReturns404() throws Exception {
        when(platformClient.updateConfiguration(any()))
                .thenThrow(new CpeNotFoundException("CPE_999", "CPE not found for update"));

        String body = """
                {"cpeId":"CPE_999","wifiBand":"BAND_2_4_GHZ","ssid":"New","encryptionType":"OPEN"}
                """;

        mockMvc.perform(put("/wifi-parameter").contentType("application/json").content(body))
                .andExpect(status().isNotFound());
    }
}
