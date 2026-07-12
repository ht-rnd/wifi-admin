package ht.wifiadmin.matteozovic.wifadmin.persistence.entity;

import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.WiFiBand;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name="wifi_configuration")
public class WiFiConfigurationEntity {
    @Id
    @Column(name = "cpeId", nullable = false,unique = true)
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name="wifiBand",nullable = false)
    private WiFiBand wiFiBand;


    @Column(name="ssid",nullable = false)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(name="encryptionType",nullable = false)
    private Encryption  encryption;

    @Column(name="password")
    private String password;

    @Column(name="lastSync")
    private Instant lastSync;

    public void updateEntity(WiFiBand wiFiBand,
                             String ssid,
                             Encryption encryption,
                             String password,
                             Instant lastSync){
        this.wiFiBand=wiFiBand;
        this.ssid=ssid;
        this.encryption=encryption;
        this.password=password;
        this.lastSync=lastSync;
    }
}
