--liquibase formatted sql

--changeset vviskov:002-seed-wifi-configuration
INSERT INTO wifi_configuration (cpe_id, wifi_band, ssid, encryption_type, password) VALUES
    ('CPE_001', 'BAND_2_4_GHZ', 'HomeNetwork',   'WPA2_PSK', 'secret123'),
    ('CPE_002', 'BAND_5_GHZ',   'OfficeWifi',    'WPA3_SAE', 'officepass'),
    ('CPE_003', 'BAND_2_4_GHZ', 'GuestNetwork',  'OPEN',     NULL),
    ('CPE_004', 'BAND_5_GHZ',   'IoTDevices',    'WPA2_PSK', 'iotpass456'),
    ('CPE_005', 'BAND_2_4_GHZ', 'BackupNetwork', 'WPA_PSK',  'backupkey');
--rollback DELETE FROM wifi_configuration WHERE cpe_id IN ('CPE_001','CPE_002','CPE_003','CPE_004','CPE_005');
