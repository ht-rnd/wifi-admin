package hr.ht.rnd.wifiadmin.security;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wifi-security")
public record WifiSecurityProperties(
        boolean enabled,
        @NotBlank String username,
        String password,
        @NotEmpty List<@NotBlank String> allowedOrigins) {

    @AssertTrue(message = "wifi-security.password must be configured when security is enabled")
    public boolean isPasswordConfigured() {
        return !enabled || (password != null && !password.isBlank());
    }
}
