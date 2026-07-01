package com.example.wifiadmin.validator;

import com.example.wifiadmin.dto.EncryptionType;
import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.exception.WifiValidationException;
import org.springframework.stereotype.Component;

@Component
public class WifiConfigurationValidator {

    public void validate(WifiConfiguration config) {
        if (config == null) {
            throw new WifiValidationException("Konfiguracija ne smije biti null");
        }

        if (config.getCpeId() == null || config.getCpeId().isBlank()) {
            throw new WifiValidationException("cpeId je obavezno");
        }

        if (config.getWifiBand() == null) {
            throw new WifiValidationException("wifiBand je obavezno");
        }

        if (config.getSsid() == null || config.getSsid().isBlank()) {
            throw new WifiValidationException("ssid je obavezno");
        }

        EncryptionType encryptionType = config.getEncryptionType();
        
        // Ako nije eksplicitno navedeno, pretpostavljamo OPEN
        if (encryptionType == null) {
            encryptionType = EncryptionType.OPEN;
        }

        validateEncryptionTypeWithPassword(encryptionType, config.getPassword());
    }

    private void validateEncryptionTypeWithPassword(EncryptionType encryptionType, String password) {
        boolean requiresPassword = isPasswordRequired(encryptionType);
        boolean hasPassword = password != null && !password.isBlank();

        if (requiresPassword && !hasPassword) {
            throw new WifiValidationException(
                "Tip šifriranja " + encryptionType + " zahtijeva lozinku"
            );
        }

        if (!requiresPassword && hasPassword && encryptionType == EncryptionType.OPEN) {
            throw new WifiValidationException(
                "OPEN mreža ne smije imati lozinku"
            );
        }
    }

    private boolean isPasswordRequired(EncryptionType encryptionType) {
        return switch (encryptionType) {
            case WEP, WPA_PSK, WPA2_PSK, WPA3_SAE, WPA2_ENTERPRISE -> true;
            case OPEN -> false;
            default -> false;
        };
    }
}
