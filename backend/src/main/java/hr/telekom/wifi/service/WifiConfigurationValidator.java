package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.WifiConfiguration;
import org.springframework.stereotype.Component;

/**
 * Enforces cross-field business rules that cannot be expressed with simple
 * Bean Validation annotations.
 */
@Component
public class WifiConfigurationValidator {

    /**
     * Validates that the password matches the encryption type:
     * <ul>
     *   <li>password-based modes (everything except {@code OPEN}) require a
     *       non-blank password;</li>
     *   <li>{@code OPEN} networks must not carry a password.</li>
     * </ul>
     */
    public void validate(WifiConfiguration config) {
        boolean hasPassword = config.password() != null && !config.password().isBlank();

        if (config.encryptionType().requiresPassword() && !hasPassword) {
            throw new InvalidWifiConfigurationException(
                    "Encryption type " + config.encryptionType() + " requires a password");
        }
        if (!config.encryptionType().requiresPassword() && hasPassword) {
            throw new InvalidWifiConfigurationException(
                    "Encryption type OPEN must not carry a password");
        }
    }
}
