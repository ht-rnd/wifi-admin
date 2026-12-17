package hr.ht.wifiadmin.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.ErrorCodes;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.exception.CpeNotFoundException;
import hr.ht.wifiadmin.exception.PlatformException;
import hr.ht.wifiadmin.exception.ValidationException;
import hr.ht.wifiadmin.security.SecurityConfig;
import hr.ht.wifiadmin.service.WifiParameterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** REST sloj: statusi i oblik odgovora prema openapi/openapi.yaml (servis je mockan). */
@WebMvcTest(WifiParameterController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "API_CLIENT")
class WifiParameterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WifiParameterService service;

    private static final WifiConfigurationDto CPE_001 = new WifiConfigurationDto(
            "CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01");

    private static final String VALID_PUT_BODY = """
            {"cpeId":"CPE_001","wifiBand":"BAND_2_4_GHZ","ssid":"Office-2G",
             "encryptionType":"WPA2_PSK","password":"seed-wifi-01"}
            """;

    @Test
    void getReturnsConfiguration() throws Exception {
        when(service.getWifiParameter("CPE_001")).thenReturn(CPE_001);

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.wifiBand").value("BAND_2_4_GHZ"))
                .andExpect(jsonPath("$.ssid").value("Office-2G"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"))
                .andExpect(jsonPath("$.password").value("seed-wifi-01"));
    }

    @Test
    void getOpenNetworkOmitsPassword() throws Exception {
        when(service.getWifiParameter("CPE_003")).thenReturn(new WifiConfigurationDto(
                "CPE_003", WifiBand.BAND_2_4_GHZ, "Guest-2G", EncryptionType.OPEN, null));

        mockMvc.perform(get("/wifi-parameter/CPE_003"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void getUnknownCpeReturns404() throws Exception {
        when(service.getWifiParameter("CPE_999")).thenThrow(new CpeNotFoundException("CPE_999"));

        mockMvc.perform(get("/wifi-parameter/CPE_999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCodes.CPE_NOT_FOUND))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void platformErrorReturns502() throws Exception {
        when(service.getWifiParameter("CPE_001")).thenThrow(
                new PlatformException("Platforma nije dostupna ili nije odgovorila na vrijeme", null));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value(ErrorCodes.PLATFORM_ERROR))
                .andExpect(jsonPath("$.message").value("Platforma nije dostupna ili nije odgovorila na vrijeme"));
    }

    @Test
    void putReturnsConfirmedConfiguration() throws Exception {
        when(service.updateWifiParameter(any())).thenReturn(CPE_001);

        mockMvc.perform(put("/wifi-parameter").contentType(MediaType.APPLICATION_JSON).content(VALID_PUT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"));
    }

    @Test
    void putMissingRequiredFieldsReturns400() throws Exception {
        mockMvc.perform(put("/wifi-parameter").contentType(MediaType.APPLICATION_JSON).content("{\"cpeId\":\"CPE_001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCodes.VALIDATION_ERROR))
                .andExpect(jsonPath("$.message").value("ssid je obavezan; wifiBand je obavezan"));

        verifyNoInteractions(service);
    }

    @Test
    void putUnknownEnumValueReturns400() throws Exception {
        mockMvc.perform(put("/wifi-parameter").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cpeId\":\"CPE_001\",\"wifiBand\":\"BAND_6_GHZ\",\"ssid\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCodes.VALIDATION_ERROR));
    }

    @Test
    void putMalformedJsonReturns400() throws Exception {
        mockMvc.perform(put("/wifi-parameter").contentType(MediaType.APPLICATION_JSON).content("{nije json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putBusinessRuleViolationReturns400() throws Exception {
        when(service.updateWifiParameter(any()))
                .thenThrow(new ValidationException("Lozinka je obavezna za tip šifriranja WPA2_PSK"));

        mockMvc.perform(put("/wifi-parameter").contentType(MediaType.APPLICATION_JSON).content(VALID_PUT_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Lozinka je obavezna za tip šifriranja WPA2_PSK"));
    }

    @Test
    void putUnknownCpeReturns404() throws Exception {
        when(service.updateWifiParameter(any())).thenThrow(new CpeNotFoundException("CPE_001"));

        mockMvc.perform(put("/wifi-parameter").contentType(MediaType.APPLICATION_JSON).content(VALID_PUT_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodKeepsItsStatus() throws Exception {
        mockMvc.perform(delete("/wifi-parameter/CPE_001"))
                .andExpect(status().isMethodNotAllowed());
    }
}
