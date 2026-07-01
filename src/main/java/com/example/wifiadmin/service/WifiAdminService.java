package com.example.wifiadmin.service;

import com.example.wifiadmin.client.WifiPlatformSoapClient;
import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.mapper.WifiConfigurationMapper;
import com.example.wifiadmin.validator.WifiConfigurationValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class WifiAdminService {

    private final WifiPlatformSoapClient soapClient;
    private final WifiConfigurationMapper configurationMapper;
    private final WifiConfigurationValidator validator;

    public WifiConfiguration getWifiConfiguration(String cpeId) {
        log.info("Dohvaćanje WiFi konfiguracije za CPE ID: {}", cpeId);
        
        var soapConfig = soapClient.getCpeConfiguration(cpeId);
        var dtoConfig = configurationMapper.toDto(soapConfig);
        
        log.info("Uspješno dohvaćena WiFi konfiguracija za CPE ID: {}", cpeId);
        return dtoConfig;
    }

    public WifiConfiguration updateWifiConfiguration(WifiConfiguration configuration) {
        log.info("Ažuriranje WiFi konfiguracije za CPE ID: {}", configuration.getCpeId());
        
        // Validacija poslovnih pravila
        validator.validate(configuration);
        
        // Mapiranje u SOAP model
        var soapConfig = configurationMapper.toSoapModel(configuration);
        
        // Poziv SOAP servisa
        var updatedSoapConfig = soapClient.updateCpeConfiguration(soapConfig);
        
        // Mapiranje povratka u REST DTO
        var updatedDtoConfig = configurationMapper.toDto(updatedSoapConfig);
        
        log.info("Uspješno ažurirana WiFi konfiguracija za CPE ID: {}", configuration.getCpeId());
        return updatedDtoConfig;
    }
}
