CREATE TABLE wifi_configuration (
    id UUID PRIMARY KEY,
    cpe_id VARCHAR(100) NOT NULL,
    wifi_band VARCHAR(50) NOT NULL,
    ssid VARCHAR(255) NOT NULL,
    encryption_type VARCHAR(50) NOT NULL,
    password TEXT
);

ALTER TABLE wifi_configuration
    ADD CONSTRAINT wifi_configuration_cpe_id_key
        UNIQUE (cpe_id);

ALTER TABLE wifi_configuration
    ADD CONSTRAINT wifi_configuration_cpe_id_check
        CHECK (length(trim(cpe_id)) > 0);

ALTER TABLE wifi_configuration
    ADD CONSTRAINT wifi_configuration_ssid_check
        CHECK (length(trim(ssid)) > 0);

ALTER TABLE wifi_configuration
    ADD CONSTRAINT wifi_configuration_wifi_band_check
        CHECK (
            wifi_band IN (
                    'BAND_2_4_GHZ',
                    'BAND_5_GHZ'
                )
            );

ALTER TABLE wifi_configuration
    ADD CONSTRAINT wifi_configuration_encryption_type_check
        CHECK (
            encryption_type IN (
                    'OPEN',
                    'WEP',
                    'WPA_PSK',
                    'WPA2_PSK',
                    'WPA3_SAE',
                    'WPA2_ENTERPRISE'
                )
            );

ALTER TABLE wifi_configuration
    ADD CONSTRAINT wifi_configuration_password_check
        CHECK (
            encryption_type = 'OPEN'
                OR (password IS NOT NULL AND length(trim(password)) > 0)
            );