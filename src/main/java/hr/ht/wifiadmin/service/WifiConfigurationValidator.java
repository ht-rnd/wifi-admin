package hr.ht.wifiadmin.service;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.exception.ValidationException;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Poslovna pravila za WiFi konfiguraciju koja se ne mogu izraziti samo anotacijama:
 * odnos tipa šifriranja i lozinke.
 *
 * <ul>
 *   <li>izostavljen {@code encryptionType} znači {@code OPEN} (OpenAPI);</li>
 *   <li>{@code OPEN}: lozinka se ne koristi i ne šalje platformi;</li>
 *   <li>{@code WPA_PSK}, {@code WPA2_PSK}, {@code WPA3_SAE}: lozinka obavezna, 8–63 ispisiva ASCII znaka;</li>
 *   <li>{@code WEP}, {@code WPA2_ENTERPRISE}: lozinka obavezna.</li>
 * </ul>
 */
@Component
public class WifiConfigurationValidator {

    private static final int MIN_PASSPHRASE_LENGTH = 8;
    private static final int MAX_PASSPHRASE_LENGTH = 63;
    private static final Pattern PRINTABLE_ASCII = Pattern.compile("[\\x20-\\x7E]+");

    /**
     * Provjerava konfiguraciju i vraća normaliziranu verziju (s popunjenim encryptionType).
     *
     * @throws ValidationException ako je povrijeđeno neko pravilo
     */
    public WifiConfigurationDto validateAndNormalize(WifiConfigurationDto config) {
        EncryptionType encryption = config.encryptionType() == null ? EncryptionType.OPEN : config.encryptionType();
        String password = config.password();

        switch (encryption) {
            case OPEN -> password = null;
            case WPA_PSK, WPA2_PSK, WPA3_SAE -> validatePassphrase(encryption, password);
            case WEP, WPA2_ENTERPRISE -> requirePassword(encryption, password);
        }

        return new WifiConfigurationDto(config.cpeId(), config.wifiBand(), config.ssid(), encryption, password);
    }

    private static void validatePassphrase(EncryptionType encryption, String password) {
        requirePassword(encryption, password);
        if (password.length() < MIN_PASSPHRASE_LENGTH || password.length() > MAX_PASSPHRASE_LENGTH) {
            throw new ValidationException("Lozinka za " + encryption + " mora imati između "
                    + MIN_PASSPHRASE_LENGTH + " i " + MAX_PASSPHRASE_LENGTH + " znaka");
        }
        if (!PRINTABLE_ASCII.matcher(password).matches()) {
            throw new ValidationException("Lozinka za " + encryption + " smije sadržavati samo ispisive ASCII znakove");
        }
    }

    private static void requirePassword(EncryptionType encryption, String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Lozinka je obavezna za tip šifriranja " + encryption);
        }
    }
}
