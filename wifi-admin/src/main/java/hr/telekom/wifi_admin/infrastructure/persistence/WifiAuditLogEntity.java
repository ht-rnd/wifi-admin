package hr.telekom.wifi_admin.infrastructure.persistence;

import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiAuditAction;
import hr.telekom.wifi_admin.domain.enums.WifiAuditStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "wifi_audit_log")
public class WifiAuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cpe_id", nullable = false, length = 80)
    private String cpeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "audit_action", nullable = false, length = 40)
    private WifiAuditAction action;

    @Column(name = "old_ssid", length = 255)
    private String oldSsid;

    @Column(name = "new_ssid", length = 255)
    private String newSsid;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_encryption_type", length = 40)
    private EncryptionType oldEncryptionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_encryption_type", length = 40)
    private EncryptionType newEncryptionType;

    @Column(name = "password_changed", nullable = false)
    private boolean passwordChanged;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 40)
    private WifiAuditStatus status;

    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WifiAuditLogEntity() {
    }

    public WifiAuditLogEntity(String cpeId, String oldSsid, String newSsid,
                              EncryptionType oldEncryptionType, EncryptionType newEncryptionType,
                              boolean passwordChanged, String correlationId, Instant createdAt) {
        this.cpeId = cpeId;
        this.action = WifiAuditAction.UPDATE_WIFI;
        this.oldSsid = oldSsid;
        this.newSsid = newSsid;
        this.oldEncryptionType = oldEncryptionType;
        this.newEncryptionType = newEncryptionType;
        this.passwordChanged = passwordChanged;
        this.status = WifiAuditStatus.SUCCESS;
        this.correlationId = correlationId;
        this.createdAt = createdAt;
    }
}
