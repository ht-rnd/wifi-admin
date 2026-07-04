package hr.telekom.wifi_admin.application;

import hr.telekom.wifi_admin.application.exception.WifiValidationException;
import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import org.springframework.stereotype.Component;

@Component
public class WifiConfigurationValidator {

    public void validate(WifiConfiguration configuration) {
        EncryptionType encryptionType = configuration.encryptionType() == null
                ? EncryptionType.OPEN
                : configuration.encryptionType();

        if (encryptionType != EncryptionType.OPEN && isBlank(configuration.password())) {
            throw new WifiValidationException("Password is required when encryption type is " + encryptionType);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
