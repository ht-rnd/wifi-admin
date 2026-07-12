package com.luv2code.ht.wifiadmin.entity;

import com.luv2code.ht.wifiadmin.exception.InvalidWifiConfigurationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

import java.util.UUID;

import static jakarta.persistence.EnumType.STRING;
import static lombok.AccessLevel.PROTECTED;

@Entity
@NoArgsConstructor(access = PROTECTED)
@Table(name = "wifi_configuration")
public class WifiConfiguration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Getter
    @Column(name = "cpe_id", nullable = false, unique = true, length = 100)
    private String cpeId;

    @Getter
    @Enumerated(STRING)
    @Column(name = "wifi_band", nullable = false, length = 50)
    private WifiBand wifiBand;

    @Getter
    @Column(name = "ssid", nullable = false, length = 255)
    private String ssid;

    @Getter
    @Enumerated(STRING)
    @Column(name = "encryption_type", nullable = false, length = 50)
    private EncryptionType encryptionType;

    @Getter
    @Column(name = "password")
    private String password;

    @Builder
    public WifiConfiguration(
            String cpeId,
            WifiBand wifiBand,
            String ssid,
            EncryptionType encryptionType,
            String password
    ) {
        if (!StringUtils.hasText(cpeId)) {
            throw new InvalidWifiConfigurationException("CPE id must not be empty");
        }

        EncryptionType resolvedEncryptionType = resolveEncryptionType(encryptionType);

        validateWifiParameters(
                wifiBand,
                ssid,
                resolvedEncryptionType,
                password
        );

        this.cpeId = cpeId;
        this.wifiBand = wifiBand;
        this.ssid = ssid;
        this.encryptionType = resolvedEncryptionType;
        this.password = normalizePassword(password);
    }

    public void updateConfiguration(
            WifiBand wifiBand,
            String ssid,
            EncryptionType encryptionType,
            String password
    ) {
        EncryptionType resolvedEncryptionType = resolveEncryptionType(encryptionType);

        validateWifiParameters(
                wifiBand,
                ssid,
                resolvedEncryptionType,
                password
        );

        this.wifiBand = wifiBand;
        this.ssid = ssid;
        this.encryptionType = resolvedEncryptionType;
        this.password = normalizePassword(password);
    }

    private EncryptionType resolveEncryptionType(EncryptionType encryptionType) {
        return encryptionType == null
                ? EncryptionType.OPEN
                : encryptionType;
    }

    private void validateWifiParameters(
            WifiBand wifiBand,
            String ssid,
            EncryptionType encryptionType,
            String password
    ) {
        if (wifiBand == null) {
            throw new InvalidWifiConfigurationException("Wifi band must not be null");
        }

        if (!StringUtils.hasText(ssid)) {
            throw new InvalidWifiConfigurationException("SSID must not be empty");
        }

        validatePassword(encryptionType, password);
    }

    private void validatePassword(
            EncryptionType encryptionType,
            String password
    ) {
        if (EncryptionType.OPEN.equals(encryptionType)
                && StringUtils.hasText(password)) {
            throw new InvalidWifiConfigurationException("Password must not be provided for OPEN WiFi networks");
        }

        if (!EncryptionType.OPEN.equals(encryptionType)
                && !StringUtils.hasText(password)) {
            throw new InvalidWifiConfigurationException("Password is required for encrypted WiFi networks");
        }
    }

    private String normalizePassword(String password) {
        return StringUtils.hasText(password) ? password : null;
    }
}
