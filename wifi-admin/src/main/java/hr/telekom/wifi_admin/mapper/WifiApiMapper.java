package hr.telekom.wifi_admin.mapper;

import hr.telekom.wifi_admin.api.dto.WifiConfigurationRequest;
import hr.telekom.wifi_admin.api.dto.WifiConfigurationResponse;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import org.springframework.stereotype.Component;

@Component
public class WifiApiMapper {

    public WifiConfiguration toDomain(WifiConfigurationRequest request) {
        EncryptionType encryptionType = request.encryptionType() == null
                ? EncryptionType.OPEN
                : request.encryptionType();

        return new WifiConfiguration(
                request.cpeId().trim(),
                request.wifiBand(),
                request.ssid().trim(),
                encryptionType,
                normalizePassword(encryptionType, request.password())
        );
    }

    public WifiConfigurationResponse toResponse(WifiConfiguration configuration) {
        return new WifiConfigurationResponse(
                configuration.cpeId(),
                configuration.wifiBand(),
                configuration.ssid(),
                configuration.encryptionType(),
                configuration.password()
        );
    }

    private String normalizePassword(EncryptionType encryptionType, String password) {
        if (encryptionType == EncryptionType.OPEN) {
            return null;
        }
        return blankToNull(password);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
