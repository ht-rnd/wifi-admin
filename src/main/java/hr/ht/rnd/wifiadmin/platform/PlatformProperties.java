package hr.ht.rnd.wifiadmin.platform;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("wifi-platform")
public record PlatformProperties(String endpoint, Duration connectTimeout, Duration readTimeout) {
}
