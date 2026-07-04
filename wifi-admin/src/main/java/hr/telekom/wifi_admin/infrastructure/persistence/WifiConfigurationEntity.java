package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import hr.telekom.wifi_admin.domain.enums.WifiConfigurationUpdateSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "wifi_configuration")
public class WifiConfigurationEntity {

    @Id
    @Column(name = "cpe_id", nullable = false, length = 80)
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "wifi_band", nullable = false, length = 40)
    private WifiBand wifiBand;

    @Column(name = "ssid", nullable = false, length = 255)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(name = "encryption_type", nullable = false, length = 40)
    private EncryptionType encryptionType;

    @Column(name = "password")
    private String password;

    @Column(name = "last_synced_at", nullable = false)
    private Instant lastSyncedAt;

    @Column(name = "last_checked_at", nullable = false)
    private Instant lastCheckedAt;

    @Column(name = "last_changed_at", nullable = false)
    private Instant lastChangedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_updated_by", nullable = false, length = 40)
    private WifiConfigurationUpdateSource lastUpdatedBy;

    @Column(name = "config_hash", nullable = false, length = 64)
    private String configHash;

    protected WifiConfigurationEntity() {
    }

    public WifiConfigurationEntity(String cpeId, WifiBand wifiBand, String ssid,
                                   EncryptionType encryptionType, String password, Instant lastSyncedAt,
                                   Instant lastCheckedAt, Instant lastChangedAt,
                                   WifiConfigurationUpdateSource lastUpdatedBy, String configHash) {
        this.cpeId = cpeId;
        this.wifiBand = wifiBand;
        this.ssid = ssid;
        this.encryptionType = encryptionType;
        this.password = password;
        this.lastSyncedAt = lastSyncedAt;
        this.lastCheckedAt = lastCheckedAt;
        this.lastChangedAt = lastChangedAt;
        this.lastUpdatedBy = lastUpdatedBy;
        this.configHash = configHash;
    }

    public String getCpeId() {
        return cpeId;
    }

    public WifiBand getWifiBand() {
        return wifiBand;
    }

    public String getSsid() {
        return ssid;
    }

    public EncryptionType getEncryptionType() {
        return encryptionType;
    }

    public String getPassword() {
        return password;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public Instant getLastCheckedAt() {
        return lastCheckedAt;
    }

    public Instant getLastChangedAt() {
        return lastChangedAt;
    }

    public WifiConfigurationUpdateSource getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public String getConfigHash() {
        return configHash;
    }
}
