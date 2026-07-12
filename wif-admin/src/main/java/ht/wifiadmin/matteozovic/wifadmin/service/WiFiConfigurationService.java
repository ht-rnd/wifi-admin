package ht.wifiadmin.matteozovic.wifadmin.service;

import ht.wifiadmin.matteozovic.wifadmin.wrapper.client.SOAPClient;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.persistence.WiFiEntityMapper;
import ht.wifiadmin.matteozovic.wifadmin.persistence.repository.WiFiConfigurationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.text.MessageFormat;
import java.time.Instant;

@Service
public class WiFiConfigurationService {
    private final SOAPClient soapClient;
    private final WiFiConfigurationRepository wiFiConfigurationRepository;
    private final WiFiEntityMapper wiFiEntityMapper;

    public WiFiConfigurationService(SOAPClient soapClient, WiFiConfigurationRepository wiFiConfigurationRepository, WiFiEntityMapper wiFiEntityMapper) {
        this.soapClient = soapClient;
        this.wiFiConfigurationRepository = wiFiConfigurationRepository;
        this.wiFiEntityMapper = wiFiEntityMapper;
    }
    public WiFiConfigurationResponse getConfigurationFromDB(String cpeId){
        return wiFiConfigurationRepository.findById(cpeId)
                .map(wiFiEntityMapper::toResponse)
                .orElseThrow(()->new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        MessageFormat.format("No record finde in local db for CPE {0}",cpeId)));
    }
    public WiFiConfigurationResponse getConfigurationFromPlatform(String cpeId){
        WiFiConfigurationResponse response=soapClient.getWiFiConfiguration(cpeId);
        saveOrUpdateConfigurationInDB(response);
        return response;
    }

    public WiFiConfigurationResponse updatePlatformAndDB(WiFiConfigurationRequest request){
        WiFiConfigurationResponse response=soapClient.putWiFiConfiguration(request);
        saveOrUpdateConfigurationInDB(response);
        return response;

    }

    public void saveOrUpdateConfigurationInDB(WiFiConfigurationResponse wiFiConfigurationResponse){
        wiFiConfigurationRepository.findById(wiFiConfigurationResponse.cpeId()).
                ifPresentOrElse(wiFiConfigurationEntity ->{
                        wiFiConfigurationEntity.updateEntity(wiFiConfigurationResponse.wifiBand()
                                        ,wiFiConfigurationResponse.ssid()
                                        ,wiFiConfigurationResponse.encryptionType()
                                        ,wiFiConfigurationResponse.password()
                                        ,Instant.now());
                        wiFiConfigurationRepository.save(wiFiConfigurationEntity);
                        },
                        ()->wiFiConfigurationRepository.save(wiFiEntityMapper.toEntity(wiFiConfigurationResponse)));
    }
}
