package hr.telekom.wifi.config;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "wifi.security.enabled=true",
        "wifi.security.username=admin",
        "wifi.security.password=secret"
})
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    WifiPlatformClient platformClient;

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsAuthenticatedRequest() throws Exception {
        when(platformClient.getConfiguration("CPE_001")).thenReturn(new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.OPEN, null));

        mockMvc.perform(get("/wifi-parameter/CPE_001").with(httpBasic("admin", "secret")))
                .andExpect(status().isOk());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}
