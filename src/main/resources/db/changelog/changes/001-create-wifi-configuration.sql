--liquibase formatted sql

--changeset vviskov:001-create-wifi-configuration
CREATE TABLE wifi_configuration (
    cpe_id          VARCHAR(100)  NOT NULL,
    wifi_band       VARCHAR(20)   NOT NULL,
    ssid            VARCHAR(255)  NOT NULL,
    encryption_type VARCHAR(30),
    password        VARCHAR(255),
    CONSTRAINT pk_wifi_configuration PRIMARY KEY (cpe_id)
);
--rollback DROP TABLE wifi_configuration;
