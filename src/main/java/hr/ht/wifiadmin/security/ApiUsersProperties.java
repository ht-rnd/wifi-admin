package hr.ht.wifiadmin.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Klijenti koji smiju zvati API (prefiks {@code wifi.security.users} u application-*.yml).
 *
 * @param users popis korisnika; lozinka se zadaje kao BCrypt hash s prefiksom {@code {bcrypt}}
 */
@Validated
@ConfigurationProperties(prefix = "wifi.security")
public record ApiUsersProperties(@NotEmpty List<@Valid ApiUser> users) {

    public record ApiUser(@NotBlank String username, @NotBlank String password) {
    }
}
