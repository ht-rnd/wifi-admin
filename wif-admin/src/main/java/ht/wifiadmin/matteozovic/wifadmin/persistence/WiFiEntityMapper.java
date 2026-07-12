package ht.wifiadmin.matteozovic.wifadmin.persistence;

import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.persistence.entity.WiFiConfigurationEntity;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class WiFiEntityMapper {
    public WiFiConfigurationResponse toResponse(WiFiConfigurationEntity entity) {
        return new WiFiConfigurationResponse(
                entity.getCpeId(),
                entity.getWiFiBand(),
                entity.getSsid(),
                entity.getEncryption(),
                entity.getPassword()
        );

    }

    public WiFiConfigurationEntity toEntity(WiFiConfigurationResponse response) {

        return WiFiConfigurationEntity.builder()
                .cpeId(response.cpeId())
                .wiFiBand(response.wifiBand())
                .ssid(response.ssid())
                .encryption(response.encryptionType())
                .password(response.password())
                .lastSync(Instant.now()).build();


    }
}
