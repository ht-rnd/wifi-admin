package hr.ht.wifi_admin.entity;

import hr.ht.wifi_admin.enumeration.Encryption;
import hr.ht.wifi_admin.enumeration.WifiBand;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "wifi_configuration")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WifiConfigurationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "cpe_id", nullable = false, unique = true)
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "wifi_band", nullable = false)
    private WifiBand wifiBand;

    @Column(name = "ssid", nullable = false)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(name = "encryption_type")
    private Encryption encryptionType;

    @Column(name = "password")
    private String password;
}
