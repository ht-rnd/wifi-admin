package ht.wifiadmin.matteozovic.wifadmin.controller;

import ht.wifiadmin.matteozovic.wifadmin.client.SOAPClient;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.WiFiBand;
import ht.wifiadmin.matteozovic.wifadmin.exceptions.RestExceptionHandler;
import ht.wifiadmin.matteozovic.wifadmin.soap.WiFiMapper;
import local.wifi_admin.platform.v1.EncryptionType;
import local.wifi_admin.platform.v1.GetCpeIdResponse;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import local.wifi_admin.platform.v1.WifiBandType;
import local.wifi_admin.platform.v1.WifiConfigurationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WiFiAdminRestController.class)
@Import({RestExceptionHandler.class, WiFiMapper.class})
class WiFiAdminRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SOAPClient soapClient;

    @Test
    void getWiFiParameters_whenCpeExists_returnsOpenApiWifiConfigurationJson() throws Exception {
        when(soapClient.getWiFiConfiguration("CPE_001"))
                .thenReturn(new WiFiConfigurationResponse(
                        "CPE_001",
                        WiFiBand.BAND_2_4_GHZ,
                        "Office-2G",
                        Encryption.WPA2_PSK,
                        "seed-wifi-01"
                ));

        mockMvc.perform(get("/wifi-parameter/{cpeId}", "CPE_001"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.wifiBand").value("BAND_2_4_GHZ"))
                .andExpect(jsonPath("$.ssid").value("Office-2G"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"))
                .andExpect(jsonPath("$.password").value("seed-wifi-01"));
    }

    @Test
    void getWiFiParameters_whenCpeDoesNotExist_returnsStandard404Error() throws Exception {
        when(soapClient.getWiFiConfiguration("UNKNOWN"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "CPE UNKNOWN not found"));

        mockMvc.perform(get("/wifi-parameter/{cpeId}", "UNKNOWN"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("CPE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("CPE UNKNOWN not found"));
    }

    @Test
    void putWiFiParameters_whenRequestIsValid_returnsOpenApiWifiConfigurationJson() throws Exception {
        when(soapClient.putWiFiConfiguration(any(WiFiConfigurationRequest.class)))
                .thenReturn(new WiFiConfigurationResponse(
                        "CPE_001",
                        WiFiBand.BAND_5_GHZ,
                        "Office-5G",
                        Encryption.WPA2_PSK,
                        "seed-wifi-01"
                ));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_001",
                                  "wifiBand": "BAND_5_GHZ",
                                  "ssid": "Office-5G",
                                  "encryptionType": "WPA2_PSK",
                                  "password": "seed-wifi-01"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.cpeId").value("CPE_001"))
                .andExpect(jsonPath("$.wifiBand").value("BAND_5_GHZ"))
                .andExpect(jsonPath("$.ssid").value("Office-5G"))
                .andExpect(jsonPath("$.encryptionType").value("WPA2_PSK"))
                .andExpect(jsonPath("$.password").value("seed-wifi-01"));

        verify(soapClient).putWiFiConfiguration(argThat(request ->
                request != null
                        && "CPE_001".equals(request.cpeId())
                        && request.wifiBand() == WiFiBand.BAND_5_GHZ
                        && "Office-5G".equals(request.ssid())
                        && request.encryptionType() == Encryption.WPA2_PSK
                        && "seed-wifi-01".equals(request.password())
        ));
    }

    @Test
    void putWiFiParameters_whenRequiredFieldIsMissing_returnsValidationError() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_001",
                                  "ssid": "Office-2G",
                                  "encryptionType": "WPA2_PSK",
                                  "password": "seed-wifi-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("wifiBand: wifiBand is required"));

        verify(soapClient, never()).putWiFiConfiguration(any());
    }

    @Test
    void putWiFiParameters_whenSecuredEncryptionHasNoPassword_returnsValidationError() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_001",
                                  "wifiBand": "BAND_2_4_GHZ",
                                  "ssid": "Office-2G",
                                  "encryptionType": "WPA2_PSK"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verify(soapClient, never()).putWiFiConfiguration(any());
    }

    @Test
    void putWiFiParameters_whenSsidIsBlank_returnsValidationError() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_001",
                                  "wifiBand": "BAND_2_4_GHZ",
                                  "ssid": "",
                                  "encryptionType": "OPEN"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verify(soapClient, never()).putWiFiConfiguration(any());
    }

    @Test
    void putWiFiParameters_whenJsonIsMalformed_returnsInvalidJsonError() throws Exception {
        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_001"
                                  "wifiBand": "BAND_2_4_GHZ"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_JSON"))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body."));

        verify(soapClient, never()).putWiFiConfiguration(any());
    }

    @Test
    void putWiFiParameters_whenSoapPlatformFails_returnsStandard502Error() throws Exception {
        when(soapClient.putWiFiConfiguration(any(WiFiConfigurationRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "SOAP platform communication error"));

        mockMvc.perform(put("/wifi-parameter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cpeId": "CPE_001",
                                  "wifiBand": "BAND_2_4_GHZ",
                                  "ssid": "Office-2G",
                                  "encryptionType": "OPEN"
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("SOAP_PLATFORM_ERROR"))
                .andExpect(jsonPath("$.message").value("SOAP platform communication error"));
    }

}
