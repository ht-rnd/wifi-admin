package hr.ht.rnd.wifiadmin.persistence;

import hr.ht.rnd.wifiadmin.api.EncryptionType;
import hr.ht.rnd.wifiadmin.api.WifiBand;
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
    private String cpeId;
    @Enumerated(EnumType.STRING)
    private WifiBand wifiBand;
    private String ssid;
    @Enumerated(EnumType.STRING)
    private EncryptionType encryptionType;
    private String password;
    private Instant synchronizedAt;

    protected WifiConfigurationEntity() {
    }

    public WifiConfigurationEntity(String cpeId, WifiBand wifiBand, String ssid,
                                   EncryptionType encryptionType, String password, Instant synchronizedAt) {
        this.cpeId = cpeId;
        this.wifiBand = wifiBand;
        this.ssid = ssid;
        this.encryptionType = encryptionType;
        this.password = password;
        this.synchronizedAt = synchronizedAt;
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

    public Instant getSynchronizedAt() {
        return synchronizedAt;
    }
}
