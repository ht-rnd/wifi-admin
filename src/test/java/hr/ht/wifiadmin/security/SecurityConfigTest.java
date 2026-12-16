package hr.ht.wifiadmin.security;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.ht.wifiadmin.api.WifiParameterController;
import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.ErrorCodes;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.service.WifiParameterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP Basic autentikacija (korisnik iz application-dev.yml) i request ID u odgovoru. */
@WebMvcTest(WifiParameterController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {

    private static final String DEV_USER = "mojtelekom";
    private static final String DEV_PASSWORD = "dev-lozinka";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WifiParameterService service;

    @Test
    void validCredentialsAreAccepted() throws Exception {
        when(service.getWifiParameter("CPE_003")).thenReturn(new WifiConfigurationDto(
                "CPE_003", WifiBand.BAND_2_4_GHZ, "Guest-2G", EncryptionType.OPEN, null));

        mockMvc.perform(get("/wifi-parameter/CPE_003").with(httpBasic(DEV_USER, DEV_PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void missingCredentialsReturn401InErrorBodyFormat() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_003"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"wifi-admin\""))
                .andExpect(jsonPath("$.code").value(ErrorCodes.UNAUTHORIZED));

        verifyNoInteractions(service);
    }

    @Test
    void frontendRequestGets401WithoutBrowserLoginPrompt() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_003").header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.code").value(ErrorCodes.UNAUTHORIZED));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_003").with(httpBasic(DEV_USER, "kriva-lozinka")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCodes.UNAUTHORIZED));

        verifyNoInteractions(service);
    }

    @Test
    void responseCarriesGeneratedRequestId() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_003"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f]{8}")));
    }

    @Test
    void requestIdFromClientIsReused() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_003").header("X-Request-Id", "mojtelekom-123"))
                .andExpect(header().string("X-Request-Id", "mojtelekom-123"));
    }

    @Test
    void unsafeRequestIdFromClientIsReplaced() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_003").header("X-Request-Id", "nije siguran <id> " + "x".repeat(100)))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f]{8}")));
    }
}
