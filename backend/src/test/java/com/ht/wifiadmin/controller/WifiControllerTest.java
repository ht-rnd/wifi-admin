package com.ht.wifiadmin.controller;

import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.inf.exception.InvalidWifiConfigException;
import com.ht.wifiadmin.inf.exception.PlatformException;
import com.ht.wifiadmin.model.dto.EncryptionType;
import com.ht.wifiadmin.model.dto.WifiBand;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.service.impl.JwtService;
import com.ht.wifiadmin.service.impl.WifiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller-slice test ({@code @WebMvcTest}) for {@link WifiController}: exercises the REST contract and
 * HTTP status mapping with the service layer mocked. Servlet filters are disabled ({@code addFilters = false})
 * so the tests focus purely on request/response handling and the {@code GlobalExceptionHandler} status codes.
 */
@WebMvcTest(WifiController.class)
@AutoConfigureMockMvc(addFilters = false)
class WifiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WifiService wifiService;

    // Security is on the classpath now, so the slice instantiates JwtAuthFilter (a Filter bean); mock its
    // JwtService dependency so the context loads. Filters are disabled, so it never actually runs here.
    @MockitoBean
    private JwtService jwtService;

    @Test
    void getReturnsConfiguration() throws Exception {
        when(wifiService.getWifiParameter("CPE_001")).thenReturn(
                new WifiConfigurationDto("CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01"));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.wifiBand").value("BAND_2_4_GHZ"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"));
    }

    @Test
    void getUnknownCpeReturns404() throws Exception {
        when(wifiService.getWifiParameter("CPE_999")).thenThrow(new CpeNotFoundException("CPE_999"));

        mockMvc.perform(get("/wifi-parameter/CPE_999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CPE_NOT_FOUND"));
    }

    @Test
    void getPlatformFailureReturns502() throws Exception {
        when(wifiService.getWifiParameter("CPE_001")).thenThrow(new PlatformException("timeout"));

        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("PLATFORM_ERROR"));
    }

    @Test
    void putValidConfigurationReturns200() throws Exception {
        var confirmed = new WifiConfigurationDto("CPE_001", WifiBand.BAND_5_GHZ, "Office-5G", EncryptionType.WPA2_PSK, "new-pass-123");
        when(wifiService.updateWifiParameter(any())).thenReturn(confirmed);

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office-5G",
                                 "encryptionType":"WPA2_PSK","password":"new-pass-123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ssid").value("Office-5G"));
    }

    @Test
    void putMissingRequiredFieldReturns400() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cpeId":"CPE_001","ssid":"Office"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void putViolatingBusinessRuleReturns400WithCode() throws Exception {
        when(wifiService.updateWifiParameter(any()))
                .thenThrow(new InvalidWifiConfigException("PASSWORD_REQUIRED", "Encryption type WPA2_PSK requires a password."));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cpeId":"CPE_001","wifiBand":"BAND_5_GHZ","ssid":"Office","encryptionType":"WPA2_PSK"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_REQUIRED"));
    }
}
