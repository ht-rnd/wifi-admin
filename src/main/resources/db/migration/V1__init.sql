CREATE TABLE wifi_configuration (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cpe_id VARCHAR(255) NOT NULL UNIQUE,
    wifi_band VARCHAR(20) NOT NULL,
    ssid VARCHAR(255) NOT NULL,
    encryption_type VARCHAR(20),
    password VARCHAR(255)
);