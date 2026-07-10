CREATE TABLE wifi_config (
    cpe_id          VARCHAR(64)              PRIMARY KEY,
    wifi_band       VARCHAR(32)              NOT NULL,
    ssid            VARCHAR(64)              NOT NULL,
    encryption_type VARCHAR(32),
    password        VARCHAR(512),
    last_synced_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL
);
