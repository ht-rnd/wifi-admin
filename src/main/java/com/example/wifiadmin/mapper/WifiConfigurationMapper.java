package com.example.wifiadmin.mapper;

import com.example.wifiadmin.dto.EncryptionType;
import com.example.wifiadmin.dto.WifiBand;
import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.generated.WifiConfigurationType;
import org.springframework.stereotype.Component;

@Component
public class WifiConfigurationMapper {

    public WifiConfiguration toDto(WifiConfigurationType soapConfig) {
        if (soapConfig == null) {
            return null;
        }

        return WifiConfiguration.builder()
                .cpeId(soapConfig.getCpeId())
                .wifiBand(WifiBand.valueOf(soapConfig.getWifiBand().value()))
                .ssid(soapConfig.getSsid())
                .encryptionType(soapConfig.getEncryptionType() != null ? 
                    EncryptionType.valueOf(soapConfig.getEncryptionType().value()) : null)
                .password(soapConfig.getPassword())
                .build();
    }

    public WifiConfigurationType toSoapModel(WifiConfiguration dto) {
        if (dto == null) {
            return null;
        }

        WifiConfigurationType soapConfig = new WifiConfigurationType();
        soapConfig.setCpeId(dto.getCpeId());
        soapConfig.setWifiBand(com.example.wifiadmin.generated.WifiBandType.fromValue(dto.getWifiBand().name()));
        soapConfig.setSsid(dto.getSsid());
        
        if (dto.getEncryptionType() != null) {
            soapConfig.setEncryptionType(
                com.example.wifiadmin.generated.EncryptionType.fromValue(dto.getEncryptionType().name())
            );
        } else {
            soapConfig.setEncryptionType(
                com.example.wifiadmin.generated.EncryptionType.fromValue("OPEN")
            );
        }
        
        soapConfig.setPassword(dto.getPassword());

        return soapConfig;
    }
}
