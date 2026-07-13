package hr.vviskov.wifiadmin.db;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.Objects;

@Entity
@Table(name = "wifi_configuration")
@Getter
@Setter
@NoArgsConstructor
public class WifiConfigurationEntity {

    @Id
    @Column(name = "cpe_id")
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "wifi_band", nullable = false)
    private WifiBand wifiBand;

    @Column(nullable = false)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(name = "encryption_type")
    private EncryptionType encryptionType;

    @Column
    private String password;

    static WifiConfigurationEntity from(WifiConfiguration domain) {
        WifiConfigurationEntity entity = new WifiConfigurationEntity();
        entity.cpeId = domain.cpeId();
        entity.wifiBand = domain.wifiBand();
        entity.ssid = domain.ssid();
        entity.encryptionType = domain.encryptionType();
        entity.password = domain.password();
        return entity;
    }

    WifiConfiguration toDomain() {
        return new WifiConfiguration(cpeId, wifiBand, ssid, encryptionType, password);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WifiConfigurationEntity e)) return false;
        return cpeId != null && cpeId.equals(e.cpeId);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
