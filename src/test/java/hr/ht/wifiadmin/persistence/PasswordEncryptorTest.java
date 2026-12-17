package hr.ht.wifiadmin.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class PasswordEncryptorTest {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String OTHER_KEY = Base64.getEncoder().encodeToString(new byte[] {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16,
            17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32});

    private final PasswordEncryptor encryptor = new PasswordEncryptor(KEY);

    @Test
    void encryptsAndDecryptsBack() {
        String stored = encryptor.convertToDatabaseColumn("seed-wifi-01");

        assertThat(stored).isNotEqualTo("seed-wifi-01").doesNotContain("seed-wifi");
        assertThat(encryptor.convertToEntityAttribute(stored)).isEqualTo("seed-wifi-01");
    }

    @Test
    void samePasswordGivesDifferentValueEachTime() {
        // novi nasumični IV za svako kriptiranje: iz baze se ne vidi koji CPE-ovi imaju istu lozinku
        assertThat(encryptor.convertToDatabaseColumn("ista-lozinka"))
                .isNotEqualTo(encryptor.convertToDatabaseColumn("ista-lozinka"));
    }

    @Test
    void nullStaysNull() {
        assertThat(encryptor.convertToDatabaseColumn(null)).isNull();
        assertThat(encryptor.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void wrongKeyCannotDecrypt() {
        String stored = encryptor.convertToDatabaseColumn("tajna-lozinka");

        assertThatThrownBy(() -> new PasswordEncryptor(OTHER_KEY).convertToEntityAttribute(stored))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void keyMustBe32Bytes() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> new PasswordEncryptor(shortKey))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32");
    }
}
