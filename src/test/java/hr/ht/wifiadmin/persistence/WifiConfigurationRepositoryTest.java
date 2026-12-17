package hr.ht.wifiadmin.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Sloj baze: Flyway migracija + JPA mapiranje + kriptiranje lozinke, na H2 bazi u memoriji.
 */
@DataJpaTest
@Import(PasswordEncryptor.class)
class WifiConfigurationRepositoryTest {

    @Autowired
    private WifiConfigurationRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void savesAndReadsConfiguration() {
        WifiConfigurationDto dto = new WifiConfigurationDto(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", EncryptionType.WPA2_PSK, "seed-wifi-01");

        repository.saveAndFlush(WifiConfigurationEntity.from(dto, Instant.now()));

        assertThat(repository.findById("CPE_001")).get()
                .extracting(WifiConfigurationEntity::toDto)
                .isEqualTo(dto);
    }

    @Test
    void passwordIsNotStoredInPlainText() {
        repository.saveAndFlush(WifiConfigurationEntity.from(new WifiConfigurationDto(
                "CPE_002", WifiBand.BAND_5_GHZ, "Office-5G", EncryptionType.WPA2_PSK, "seed-wifi-02"), Instant.now()));

        String stored = jdbc.queryForObject(
                "SELECT password_encrypted FROM wifi_configuration WHERE cpe_id = 'CPE_002'", String.class);

        assertThat(stored).isNotBlank().doesNotContain("seed-wifi-02");
    }

    @Test
    void openNetworkWithoutPassword() {
        WifiConfigurationDto open = new WifiConfigurationDto(
                "CPE_003", WifiBand.BAND_2_4_GHZ, "Guest-2G", EncryptionType.OPEN, null);

        repository.saveAndFlush(WifiConfigurationEntity.from(open, Instant.now()));

        assertThat(repository.findById("CPE_003")).get()
                .extracting(WifiConfigurationEntity::toDto)
                .isEqualTo(open);
    }

    @Test
    void savingSameCpeAgainUpdatesRow() {
        repository.saveAndFlush(WifiConfigurationEntity.from(new WifiConfigurationDto(
                "CPE_004", WifiBand.BAND_5_GHZ, "Staro", EncryptionType.OPEN, null), Instant.now()));
        repository.saveAndFlush(WifiConfigurationEntity.from(new WifiConfigurationDto(
                "CPE_004", WifiBand.BAND_5_GHZ, "Novo", EncryptionType.OPEN, null), Instant.now()));

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById("CPE_004").orElseThrow().toDto().ssid()).isEqualTo("Novo");
    }

    @Test
    void findsLeastRecentlySyncedFirstAndRespectsLimit() {
        Instant now = Instant.now();
        saveSyncedAt("CPE_NEW", now);
        saveSyncedAt("CPE_OLDEST", now.minus(3, ChronoUnit.DAYS));
        saveSyncedAt("CPE_OLD", now.minus(1, ChronoUnit.DAYS));

        assertThat(repository.findCpeIdsLeastRecentlySynced(PageRequest.ofSize(2)))
                .containsExactly("CPE_OLDEST", "CPE_OLD");
    }

    private void saveSyncedAt(String cpeId, Instant syncedAt) {
        repository.saveAndFlush(WifiConfigurationEntity.from(new WifiConfigurationDto(
                cpeId, WifiBand.BAND_5_GHZ, "x", EncryptionType.OPEN, null), syncedAt));
    }
}
