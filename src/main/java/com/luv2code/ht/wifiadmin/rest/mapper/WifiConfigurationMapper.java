package com.luv2code.ht.wifiadmin.rest.mapper;

import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
public class WifiConfigurationMapper {

    public WifiConfigurationDTO toDTO(WifiConfiguration entity) {
        Assert.notNull(entity, "Entity cannot be null");
        return new WifiConfigurationDTO(
                entity.getCpeId(),
                entity.getWifiBand(),
                entity.getSsid(),
                entity.getEncryptionType(),
                entity.getPassword()
        );
    }


    public WifiConfiguration toEntity(WifiConfigurationDTO dto) {
        Assert.notNull(dto, "DTO cannot be null");
        return WifiConfiguration.builder()
                .cpeId(dto.cpeId())
                .wifiBand(dto.wifiBand())
                .ssid(dto.ssid())
                .encryptionType(dto.encryptionType())
                .password(dto.password())
                .build();
    }
}
