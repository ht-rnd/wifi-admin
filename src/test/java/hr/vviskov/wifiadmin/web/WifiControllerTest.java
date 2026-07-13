package hr.vviskov.wifiadmin.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.CpeNotFoundException;
import hr.vviskov.wifiadmin.domain.exception.PlatformException;
import hr.vviskov.wifiadmin.domain.exception.WifiValidationException;
import hr.vviskov.wifiadmin.service.WifiService;
import hr.vviskov.wifiadmin.web.error.ApiExceptionHandler;
import hr.vviskov.wifiadmin.web.generated.model.EncryptionTypeDto;
import hr.vviskov.wifiadmin.web.generated.model.WifiBandDto;
import hr.vviskov.wifiadmin.web.generated.model.WifiConfigurationDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import hr.vviskov.wifiadmin.config.SecurityConfig;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WifiController.class)
@Import({WifiWebMapper.class, ApiExceptionHandler.class, SecurityConfig.class})
@WithMockUser
class WifiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WifiService service;

    @Test
    void getReturns200WithConfiguration() throws Exception {
        when(service.getConfiguration("CPE_001")).thenReturn(new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Home", EncryptionType.WPA2_PSK, "secret"));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.wifiBand").value("BAND_2_4_GHZ"))
                .andExpect(jsonPath("$.ssid").value("Home"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"))
                .andExpect(jsonPath("$.password").value("secret"));
    }

    @Test
    void getReturns404WithErrorBodyWhenCpeNotFound() throws Exception {
        when(service.getConfiguration("MISSING")).thenThrow(new CpeNotFoundException("MISSING"));

        mockMvc.perform(get("/wifi-parameter/MISSING"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("cpe.not_found"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("MISSING")));
    }

    @Test
    void getReturns502OnPlatformFailure() throws Exception {
        when(service.getConfiguration("CPE_001"))
                .thenThrow(new PlatformException("timeout", new RuntimeException()));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("platform.error"));
    }

    @Test
    void putReturns200WithUpdatedConfiguration() throws Exception {
        WifiConfigurationDto dto = new WifiConfigurationDto("CPE_001", WifiBandDto._5_GHZ, "Office");
        dto.setEncryptionType(EncryptionTypeDto.WPA2_PSK);
        dto.setPassword("secret");

        when(service.updateConfiguration(any())).thenReturn(new WifiConfiguration(
                "CPE_001", WifiBand.BAND_5_GHZ, "Office", EncryptionType.WPA2_PSK, "secret"));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"));
    }

    @Test
    void putReturns400WhenRequestMissesRequiredField() throws Exception {
        String body = """
                { "cpeId": "CPE_001", "ssid": "Office" }
                """;

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").exists());
    }

    @Test
    void putReturns400WhenBusinessRuleFails() throws Exception {
        WifiConfigurationDto dto = new WifiConfigurationDto("CPE_001", WifiBandDto._5_GHZ, "Office");
        dto.setEncryptionType(EncryptionTypeDto.WPA2_PSK);

        when(service.updateConfiguration(any()))
                .thenThrow(new WifiValidationException("password.required", "password required"));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("password.required"));
    }

    @Test
    void putReturns404WhenPlatformReportsMissingCpe() throws Exception {
        WifiConfigurationDto dto = new WifiConfigurationDto("MISSING", WifiBandDto._2_4_GHZ, "Guest");
        dto.setEncryptionType(EncryptionTypeDto.OPEN);

        when(service.updateConfiguration(any())).thenThrow(new CpeNotFoundException("MISSING"));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("cpe.not_found"));
    }

    @Test
    void putReturns502OnPlatformFailure() throws Exception {
        WifiConfigurationDto dto = new WifiConfigurationDto("CPE_001", WifiBandDto._2_4_GHZ, "Guest");
        dto.setEncryptionType(EncryptionTypeDto.OPEN);

        when(service.updateConfiguration(any()))
                .thenThrow(new PlatformException("internal SQL detail", new RuntimeException()));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("platform.error"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("internal SQL detail"))));
    }

    @Test
    void unsupportedMethodReturnsErrorBody() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/wifi-parameter/CPE_001"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").exists())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void unsupportedMediaTypeReturnsErrorBody() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").exists())
                .andExpect(jsonPath("$.message").exists());
    }
}
