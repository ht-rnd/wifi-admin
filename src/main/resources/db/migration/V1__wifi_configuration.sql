-- Lokalna kopija WiFi konfiguracija dohvaćenih s platforme.
CREATE TABLE wifi_configuration (
    cpe_id             VARCHAR(64)  NOT NULL PRIMARY KEY,
    wifi_band          VARCHAR(20)  NOT NULL,
    ssid               VARCHAR(32)  NOT NULL,
    encryption_type    VARCHAR(20)  NOT NULL,
    password_encrypted VARCHAR(512),             -- AES-GCM, Base64 (IV + šifrat); NULL za OPEN
    synced_at          TIMESTAMP WITH TIME ZONE NOT NULL  -- kad je zapis zadnji put usklađen s platformom
);
