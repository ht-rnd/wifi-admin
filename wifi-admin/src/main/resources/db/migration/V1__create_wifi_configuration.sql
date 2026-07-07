create table wifi_configuration (
    cpe_id varchar(80) primary key,
    wifi_band varchar(40) not null,
    ssid varchar(255) not null,
    encryption_type varchar(40) not null,
    password varchar(255),
    last_synced_at timestamp with time zone not null
);
