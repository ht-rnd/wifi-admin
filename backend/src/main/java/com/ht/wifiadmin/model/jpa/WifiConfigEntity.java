package com.ht.wifiadmin.model.jpa;

import com.ht.wifiadmin.model.converter.EncryptedStringConverter;
import com.ht.wifiadmin.model.dto.EncryptionType;
import com.ht.wifiadmin.model.dto.WifiBand;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Locally stored copy of a CPE's WiFi configuration — the read cache the REST layer serves from. The
 * {@code password} is encrypted at rest via {@link EncryptedStringConverter}; {@code lastSyncedAt} drives
 * the cache-freshness (TTL) check.
 */
@Entity
@Table(name = "wifi_config")
@Getter
@Setter
public class WifiConfigEntity {

    @Id
    @Column(name = "cpe_id", nullable = false, length = 64)
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "wifi_band", nullable = false, length = 32)
    private WifiBand wifiBand;

    @Column(nullable = false, length = 64)
    private String ssid;

    @Enumerated(EnumType.STRING)
    @Column(name = "encryption_type", length = 32)
    private EncryptionType encryptionType;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String password;

    @Column(name = "last_synced_at", nullable = false)
    private Instant lastSyncedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
