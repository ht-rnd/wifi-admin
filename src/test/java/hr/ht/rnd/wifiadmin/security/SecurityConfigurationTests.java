package hr.ht.rnd.wifiadmin.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "wifi-security.enabled=true",
        "wifi-security.username=secured-user",
        "wifi-security.password=secured-password"
})
@AutoConfigureMockMvc
class SecurityConfigurationTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiRequiresAuthenticationWhenSecurityIsEnabled() throws Exception {
        mockMvc.perform(get("/wifi-parameter/CPE_001"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/wifi-parameter/CPE_001")
                        .with(httpBasic("secured-user", "secured-password")))
                .andExpect(status().isNotFound());
    }
}
