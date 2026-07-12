package com.luv2code.ht.wifiadmin.rest.controller;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.service.WifiConfigurationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WifiConfigurationController.class)
@TestPropertySource(properties = "wifi-admin.security.api-key=super-secret-key-123")
class WifiConfigurationControllerTest {

    private static final String AUTH_HEADER = "X-API-KEY";
    private static final String MOCK_API_KEY = "super-secret-key-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WifiConfigurationService wifiConfigurationService;

    @BeforeEach
    void setUp() {
        reset(wifiConfigurationService);
    }

    @Test
    void shouldReturnConfigurationSuccessfully() throws Exception {
        String cpeId = "CPE-777";
        WifiConfigurationDTO mockResponse = new WifiConfigurationDTO(
                cpeId, WifiBand.BAND_5_GHZ, "Home_SSID", EncryptionType.WPA2_PSK, "plainPassword"
        );

        when(wifiConfigurationService.getWifiConfiguration(cpeId)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/wifi-parameter/{cpeId}", cpeId)
                        .header(AUTH_HEADER, MOCK_API_KEY)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.cpeId").value(cpeId));

        verify(wifiConfigurationService, times(1)).getWifiConfiguration(cpeId);
    }

    @Test
    void shouldUpdateConfigurationSuccessfully() throws Exception {
        WifiConfigurationDTO inputDto = new WifiConfigurationDTO(
                "CPE-777", WifiBand.BAND_2_4_GHZ, "New_SSID", EncryptionType.WPA3_SAE, "newPassword"
        );

        when(wifiConfigurationService.updateWifiConfiguration(any(WifiConfigurationDTO.class)))
                .thenReturn(inputDto);

        mockMvc.perform(put("/api/v1/wifi-parameter")
                        .header(AUTH_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inputDto))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(wifiConfigurationService, times(1)).updateWifiConfiguration(any(WifiConfigurationDTO.class));
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyIsInvalid() throws Exception {
        mockMvc.perform(put("/api/v1/wifi-parameter")
                        .header(AUTH_HEADER, MOCK_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"cpeId\": null }")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(wifiConfigurationService);
    }

    @Test
    void shouldReturn401UnauthorizedWhenApiKeyIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/wifi-parameter/CPE-777")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(wifiConfigurationService);
    }
}