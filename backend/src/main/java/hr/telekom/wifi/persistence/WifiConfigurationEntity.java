package hr.telekom.wifi.persistence;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Persistent copy of a CPE's WiFi configuration. The platform remains the
 * source of truth; this table is a local cache kept in sync via write-through
 * updates and the nightly scheduler.
 */
@Entity
@Table(name = "wifi_configuration")
public class WifiConfigurationEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WifiBand wifiBand;

    @Column(nullable = false)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EncryptionType encryptionType;

    private String password;

    @Column(nullable = false)
    private Instant updatedAt;

    protected WifiConfigurationEntity() {
        // for JPA
    }

    public WifiConfigurationEntity(String cpeId, WifiBand wifiBand, String ssid,
                                   EncryptionType encryptionType, String password, Instant updatedAt) {
        this.cpeId = cpeId;
        this.wifiBand = wifiBand;
        this.ssid = ssid;
        this.encryptionType = encryptionType;
        this.password = password;
        this.updatedAt = updatedAt;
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

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
