package hr.ht.wifiadmin.persistence;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Redak tablice {@code wifi_configuration}: lokalna kopija konfiguracije s platforme. */
@Entity
@Table(name = "wifi_configuration")
public class WifiConfigurationEntity {

    @Id
    @Column(name = "cpe_id")
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "wifi_band", nullable = false)
    private WifiBand wifiBand;

    @Column(name = "ssid", nullable = false)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(name = "encryption_type", nullable = false)
    private EncryptionType encryptionType;

    @Convert(converter = PasswordEncryptor.class)
    @Column(name = "password_encrypted")
    private String password;

    @Column(name = "synced_at", nullable = false)
    private Instant syncedAt;

    protected WifiConfigurationEntity() {
        // za JPA
    }

    public static WifiConfigurationEntity from(WifiConfigurationDto dto, Instant syncedAt) {
        WifiConfigurationEntity entity = new WifiConfigurationEntity();
        entity.cpeId = dto.cpeId();
        entity.wifiBand = dto.wifiBand();
        entity.ssid = dto.ssid();
        entity.encryptionType = dto.encryptionType() == null ? EncryptionType.OPEN : dto.encryptionType();
        entity.password = dto.password();
        entity.syncedAt = syncedAt;
        return entity;
    }

    public WifiConfigurationDto toDto() {
        return new WifiConfigurationDto(cpeId, wifiBand, ssid, encryptionType, password);
    }

    public Instant getSyncedAt() {
        return syncedAt;
    }
}
