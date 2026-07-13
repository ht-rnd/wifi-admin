package hr.telekom.wifi.web;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.web.dto.WifiConfigurationDto;
import org.springframework.stereotype.Component;

/**
 * Maps between the REST {@link WifiConfigurationDto} and the domain
 * {@link WifiConfiguration}. Applies the OpenAPI default of {@code OPEN} when
 * the request omits an encryption type.
 */
@Component
public class WifiConfigurationMapper {

    public WifiConfiguration toDomain(WifiConfigurationDto dto) {
        EncryptionType encryption = dto.encryptionType() != null ? dto.encryptionType() : EncryptionType.OPEN;
        return new WifiConfiguration(
                dto.cpeId(),
                dto.wifiBand(),
                dto.ssid(),
                encryption,
                dto.password()
        );
    }

    public WifiConfigurationDto toDto(WifiConfiguration config) {
        return new WifiConfigurationDto(
                config.cpeId(),
                config.wifiBand(),
                config.ssid(),
                config.encryptionType(),
                config.password()
        );
    }
}
