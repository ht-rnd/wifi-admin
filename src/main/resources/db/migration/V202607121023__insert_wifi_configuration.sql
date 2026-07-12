INSERT INTO wifi_configuration (id, cpe_id, wifi_band, ssid, encryption_type, password)
VALUES (gen_random_uuid(), 'CPE_001', 'BAND_2_4_GHZ', 'MojTelekom-2G-Home', 'WPA2_PSK', 'sigurnaLozinka123'),
       (gen_random_uuid(), 'CPE_002', 'BAND_5_GHZ', 'MojTelekom-5G-Home', 'WPA2_PSK', 'lozinka5GhzSuper'),
       (gen_random_uuid(), 'CPE_003', 'BAND_2_4_GHZ', 'Office-Guest-2.4', 'WPA2_PSK', 'gost12345'),
       (gen_random_uuid(), 'CPE_014', 'BAND_5_GHZ', 'Office-Fast-5G', 'WPA3_SAE', 'topSecretPass987'),
       (gen_random_uuid(), 'CPE_005', 'BAND_2_4_GHZ', 'Caffe_Bar_Free', 'OPEN', ''),
       (gen_random_uuid(), 'CPE_006', 'BAND_5_GHZ', 'Home-Smart-Net', 'WPA2_PSK', 'pametnaKuca2026'),
       (gen_random_uuid(), 'CPE_007', 'BAND_2_4_GHZ', 'Telekom-Backup', 'WPA_PSK', 'backupPass!'),
       (gen_random_uuid(), 'CPE_008', 'BAND_5_GHZ', 'Gaming-Zone-5G', 'WPA3_SAE', 'brzoIsigurno1'),
       (gen_random_uuid(), 'CPE_009', 'BAND_2_4_GHZ', 'IoT-Devices-Net', 'WPA2_PSK', 'iotSecurePass'),
       (gen_random_uuid(), 'CPE_010', 'BAND_5_GHZ', 'Conference-Room', 'WPA2_PSK', 'konfa2026'),
       (gen_random_uuid(), 'CPE_011', 'BAND_2_4_GHZ', 'Testing-Lab-2.4', 'OPEN', ''),
       (gen_random_uuid(), 'CPE_012', 'BAND_5_GHZ', 'Lab-HighSpeed', 'WPA3_SAE', 'ultimateTesting99');