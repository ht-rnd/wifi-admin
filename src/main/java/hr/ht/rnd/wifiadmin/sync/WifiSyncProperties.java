package hr.ht.rnd.wifiadmin.sync;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("wifi-sync")
public record WifiSyncProperties(
        boolean enabled,
        boolean syncOnStartup,
        @NotBlank String cron,
        @NotBlank String zone,
        @Min(1) int maxCpes,
        @NotEmpty List<@NotBlank String> cpeIds) {
}
