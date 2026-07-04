package hr.telekom.wifi_admin.application.port;

import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WifiConfigurationStore {

    Optional<WifiConfiguration> findByCpeId(String cpeId);

    Page<WifiConfiguration> findAll(Pageable pageable);

    WifiConfiguration save(WifiConfiguration configuration, WifiConfigurationUpdateSource updateSource);
}
