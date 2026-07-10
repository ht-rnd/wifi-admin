package com.ht.wifiadmin.model.converter;

import com.ht.wifiadmin.inf.config.CryptoProperties;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * JPA converter that encrypts a string column at rest with AES-256-GCM, so the stored WiFi password is never
 * persisted in clear text — only a holder of the key (never the raw database) can recover it.
 *
 * <p>Hardening beyond a plain AES key:
 * <ul>
 *   <li><b>Key derivation (HKDF-SHA256).</b> The AES-256 key is derived from {@code app.crypto.secret} via
 *       HKDF rather than using the secret's raw bytes, so any-length secret works and the key is bound to
 *       this purpose (an {@code info} context string).</li>
 *   <li><b>Authenticated + unique.</b> A fresh random 12-byte IV per value and the 128-bit GCM tag give
 *       confidentiality and tamper detection.</li>
 *   <li><b>Versioned for rotation.</b> The stored value is {@code <version>:base64(iv || ciphertext+tag)}
 *       where {@code <version>} comes from {@code app.crypto.key-version} (default {@code v1}); the prefix
 *       lets the key/scheme be rotated later ({@code v2}, …) without ambiguity.</li>
 *   <li><b>Fail-fast.</b> A secret shorter than {@code app.crypto.min-secret-length} (default 32) aborts
 *       startup with a clear message.</li>
 * </ul>
 *
 * <p><b>Production note:</b> the security rests entirely on the secret. Prefer a KMS / secrets manager
 * (envelope encryption) over a plain environment variable; never reuse the dev default.
 */
@Component
@Converter
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String MAC_ALGORITHM = "HmacSHA256";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int AES_KEY_BYTES = 32;      // AES-256
    private static final String VERSION_SEPARATOR = ":";
    /** HKDF {@code info} — binds the derived key to this application and purpose. */
    private static final byte[] HKDF_INFO = "wifi-admin/password-at-rest".getBytes(StandardCharsets.UTF_8);

    private final SecretKeySpec key;
    /** Version tag written onto new ciphertexts, from {@code app.crypto.key-version}. */
    private final String keyVersion;
    private final SecureRandom random = new SecureRandom();

    /**
     * Derives the AES-256 key from the configured secret via HKDF and validates the secret at startup.
     *
     * @param properties supplies the secret, the minimum secret length, and the write key-version
     * @throws IllegalStateException if the secret is missing or shorter than {@code app.crypto.min-secret-length}
     */
    public EncryptedStringConverter(CryptoProperties properties) {
        String secret = properties.secret();
        int minLength = properties.minSecretLength();
        if (!StringUtils.hasText(secret) || secret.length() < minLength) {
            throw new IllegalStateException(
                    "app.crypto.secret must be set and at least " + minLength
                            + " characters — use a random 32-byte value (WIFI_DB_SECRET in prod)");
        }
        this.key = new SecretKeySpec(hkdf(secret.getBytes(StandardCharsets.UTF_8), AES_KEY_BYTES), "AES");
        this.keyVersion = properties.keyVersion();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Encrypts with AES-256-GCM under a fresh random IV and returns
     * {@code <version>:base64(iv || ciphertext+tag)}. {@code null} maps to {@code null}.
     *
     * @param attribute the clear-text value to encrypt (may be {@code null})
     * @return the versioned, base64-encoded ciphertext, or {@code null}
     * @throws IllegalStateException if encryption fails
     */
    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(cipherText, 0, out, iv.length, cipherText.length);
            return keyVersion + VERSION_SEPARATOR + Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt value for persistence", e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Reverses {@link #convertToDatabaseColumn}: strips the version prefix, base64-decodes, splits off the
     * leading IV, and AES-GCM decrypts (the GCM tag authenticates the ciphertext). {@code null} maps to
     * {@code null}.
     *
     * @param dbData the stored versioned base64 value (may be {@code null})
     * @return the decrypted clear-text, or {@code null}
     * @throws IllegalStateException if the version is unsupported, or decryption / tag verification fails
     */
    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        try {
            byte[] in = Base64.getDecoder().decode(stripVersion(dbData));
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, in, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(in, IV_LENGTH, in.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to decrypt persisted value", e);
        }
    }

    /**
     * Strips a {@code vN:} version prefix. All versions decrypt under the current key (the tag is just a
     * label until true multi-key rotation is added), so any {@code vN} is accepted; a value without a
     * recognisable prefix is treated as legacy (pre-versioning).
     */
    private static String stripVersion(String dbData) {
        int sep = dbData.indexOf(VERSION_SEPARATOR);
        if (sep > 0 && dbData.substring(0, sep).matches("v\\d+")) {
            return dbData.substring(sep + 1);
        }
        return dbData; // pre-versioning / no recognisable version prefix
    }

    /**
     * HKDF-SHA256 (RFC 5869): extract a pseudo-random key from the input, then expand it to {@code length}
     * bytes. One HMAC block (32 bytes) covers the AES-256 key, so a single expand round suffices.
     */
    private static byte[] hkdf(byte[] secret, int length) {
        try {
            Mac mac = Mac.getInstance(MAC_ALGORITHM);
            // Extract: PRK = HMAC(salt of zeros, secret) — a zero salt is the RFC default when none is given.
            mac.init(new SecretKeySpec(new byte[mac.getMacLength()], MAC_ALGORITHM));
            byte[] prk = mac.doFinal(secret);
            // Expand: OKM = HMAC(PRK, info || 0x01).
            mac.init(new SecretKeySpec(prk, MAC_ALGORITHM));
            mac.update(HKDF_INFO);
            mac.update((byte) 0x01);
            byte[] okm = mac.doFinal();
            byte[] out = new byte[length];
            System.arraycopy(okm, 0, out, 0, length);
            return out;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to derive the encryption key", e);
        }
    }
}
