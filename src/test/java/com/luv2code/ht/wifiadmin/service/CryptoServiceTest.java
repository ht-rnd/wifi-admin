package com.luv2code.ht.wifiadmin.service;

import com.luv2code.ht.wifiadmin.exception.CryptoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CryptoServiceTest {

    private static final String VALID_16_BYTE_KEY = "abcdefghijklmnop";

    private CryptoService cryptoService;

    @BeforeEach
    void setUp() {
        cryptoService = new CryptoService(VALID_16_BYTE_KEY);
    }

    @Test
    void shouldEncryptPlainText() {
        String plainText = "my-secret-password-123";

        String encrypted = cryptoService.encrypt(plainText);

        assertThat(encrypted).isNotNull().isNotEqualTo(plainText);
        assertThat(encrypted).matches("^[a-zA-Z0-9+/]*={0,2}$");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void shouldReturnNullWhenEncryptingEmptyText(String input) {
        String result = cryptoService.encrypt(input);

        assertThat(result).isNull();
    }

    @Test
    void shouldDecryptTextSuccessfully() {
        String originalText = "wifi-zone-secure";
        String encryptedText = cryptoService.encrypt(originalText);

        String decryptedText = cryptoService.decrypt(encryptedText);

        assertThat(decryptedText).isEqualTo(originalText);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void shouldReturnNullWhenDecryptingEmptyText(String input) {
        String result = cryptoService.decrypt(input);

        assertThat(result).isNull();
    }

    @Test
    void shouldThrowCryptoExceptionOnCorruptedData() {
        String invalidEncryptedText = "not-a-valid-base64-or-encrypted-payload";

        assertThatThrownBy(() -> cryptoService.decrypt(invalidEncryptedText))
                .isInstanceOf(CryptoException.class)
                .hasMessage("Failed to decrypt secure string token")
                .hasCauseInstanceOf(Exception.class);
    }
}