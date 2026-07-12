package hr.vviskov.wifiadmin.db;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordEncryptorTest {

    private PasswordEncryptor encryptor;

    @BeforeEach
    void setUp() {
        // 32-byte key base64-encoded: "wifi-admin-local-secret-key-1234"
        encryptor = new PasswordEncryptor("d2lmaS1hZG1pbi1sb2NhbC1zZWNyZXQta2V5LTEyMzQ=");
    }

    @Test
    void encryptThenDecryptReturnsOriginal() {
        String result = encryptor.decrypt(encryptor.encrypt("secret123"));
        assertThat(result).isEqualTo("secret123");
    }

    @Test
    void encryptProducesDifferentCiphertextEachTime() {
        String first = encryptor.encrypt("secret123");
        String second = encryptor.encrypt("secret123");
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void encryptNullReturnsNull() {
        assertThat(encryptor.encrypt(null)).isNull();
    }

    @Test
    void decryptNullReturnsNull() {
        assertThat(encryptor.decrypt(null)).isNull();
    }

    @Test
    void decryptInvalidCiphertextThrowsIllegalState() {
        assertThatThrownBy(() -> encryptor.decrypt("notvalidbase64!!!"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void constructorRejectsKeyThatIsNot32Bytes() {
        assertThatThrownBy(() -> new PasswordEncryptor("dG9vc2hvcnQ="))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
    }
}
