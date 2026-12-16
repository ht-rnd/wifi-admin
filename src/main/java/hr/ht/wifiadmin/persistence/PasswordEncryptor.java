package hr.ht.wifiadmin.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Kriptira WiFi lozinku pri spremanju u bazu i dekriptira je pri čitanju (AES-256-GCM).
 *
 * <p>Lozinka se ne može hashirati jer je GET mora vratiti. U bazi se zato sprema
 * {@code Base64(IV + šifrat)}, s novim nasumičnim IV-om za svaki zapis.
 * Ključ dolazi iz {@code wifi.password-encryption-key} (varijabla okoline WIFI_PASSWORD_KEY).
 */
@Component
@Converter
public class PasswordEncryptor implements AttributeConverter<String, String> {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int KEY_LENGTH_BYTES = 32;
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public PasswordEncryptor(@Value("${wifi.password-encryption-key}") String base64Key) {
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        if (keyBytes.length != KEY_LENGTH_BYTES) {
            throw new IllegalArgumentException(
                    "wifi.password-encryption-key mora biti Base64 od točno " + KEY_LENGTH_BYTES + " bajta");
        }
        this.key = new SecretKeySpec(keyBytes, "AES");
    }

    /** Lozinka → vrijednost za bazu. */
    @Override
    public String convertToDatabaseColumn(String password) {
        if (password == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));

            byte[] ivAndEncrypted = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return Base64.getEncoder().encodeToString(ivAndEncrypted);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Kriptiranje lozinke nije uspjelo", e);
        }
    }

    /** Vrijednost iz baze → lozinka. */
    @Override
    public String convertToEntityAttribute(String stored) {
        if (stored == null) {
            return null;
        }
        try {
            ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(stored));
            byte[] iv = new byte[IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Dekriptiranje lozinke nije uspjelo (krivi ključ?)", e);
        }
    }
}
