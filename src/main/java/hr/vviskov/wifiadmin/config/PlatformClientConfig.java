package hr.vviskov.wifiadmin.config;

import hr.vviskov.wifiadmin.platform.WifiPlatformPortFactory;
import hr.vviskov.wifiadmin.platform.generated.WifiPlatformPortType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PlatformClientConfig {

    @Bean
    WifiPlatformPortType wifiPlatformPort(PlatformProperties props) {
        return WifiPlatformPortFactory.create(props);
    }
}
