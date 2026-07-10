package com.ht.wifiadmin.inf.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Encryption configuration ({@code app.crypto.*}) for at-rest protection of the stored WiFi password.
 *
 * @param secret          encryption secret. It is not used as the AES key directly —
 *                        {@code EncryptedStringConverter} derives an AES-256 key from it via HKDF. Override
 *                        per environment; in prod supply it from a secrets manager, not a plain env var.
 * @param keyVersion      version tag written onto new ciphertexts ({@code v1}, {@code v2}, …) so the scheme
 *                        can be rotated; defaults to {@code v1}.
 * @param minSecretLength minimum accepted secret length — the app refuses to start below it; defaults to 32.
 */
@ConfigurationProperties(prefix = "app.crypto")
public record CryptoProperties(String secret, String keyVersion, Integer minSecretLength) {

    public CryptoProperties {
        keyVersion = (keyVersion == null || keyVersion.isBlank()) ? "v1" : keyVersion;
        minSecretLength = (minSecretLength == null) ? 32 : minSecretLength;
    }
}
