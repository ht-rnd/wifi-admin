package com.luv2code.ht.wifiadmin.service;

import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.exception.CpeNotFoundException;
import com.luv2code.ht.wifiadmin.soap.WifiPlatformSoapClient;
import com.luv2code.ht.wifiadmin.soap.WifiPlatformSoapMapper;
import com.luv2code.ht.wifiadmin.repository.WifiConfigurationRepository;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.rest.mapper.WifiConfigurationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WifiConfigurationService {

    private final WifiConfigurationRepository wifiConfigurationRepository;
    private final WifiConfigurationMapper wifiConfigurationMapper;
    private final WifiPlatformSoapMapper wifiPlatformSoapMapper;
    private final WifiPlatformSoapClient wifiPlatformSoapClient;
    private final CryptoService cryptoService;

    public WifiConfigurationDTO getWifiConfiguration(String cpeId) {
        var wifiConfiguration = getWifiConfigurationEntity(cpeId);
        var responseDto = wifiConfigurationMapper.toDTO(wifiConfiguration);
        return new WifiConfigurationDTO(
                responseDto.cpeId(),
                responseDto.wifiBand(),
                responseDto.ssid(),
                responseDto.encryptionType(),
                cryptoService.decrypt(wifiConfiguration.getPassword())
        );
    }

    public Page<WifiConfiguration> getWifiConfigurations(Pageable pageable) {
        return wifiConfigurationRepository.findAll(pageable);
    }

    @Transactional
    public WifiConfigurationDTO updateWifiConfiguration(WifiConfigurationDTO wifiConfigurationDTO) {
        String cpeId = wifiConfigurationDTO.cpeId();
        var existingWifiConfiguration = getWifiConfigurationEntity(wifiConfigurationDTO.cpeId());

        var secureToken = cryptoService.encrypt(wifiConfigurationDTO.password());

        log.info("Sending SOAP update request to remote WiFi platform for CPE ID: [{}]", cpeId);
        var request = wifiPlatformSoapMapper.toUpdateRequest(wifiConfigurationDTO);
        var response = wifiPlatformSoapClient.updateCpeId(request);
        log.info("Remote WiFi platform successfully updated configuration for CPE ID: [{}]", cpeId);

        var platformWifiConfiguration = wifiPlatformSoapMapper.toEntity(response);

        log.debug("Updating local database state with synchronized platform values for CPE ID: [{}]", cpeId);
        existingWifiConfiguration.updateConfiguration(
                platformWifiConfiguration.getWifiBand(),
                platformWifiConfiguration.getSsid(),
                platformWifiConfiguration.getEncryptionType(),
                secureToken
        );

        var updatedWifiConfiguration = wifiConfigurationRepository.save(existingWifiConfiguration);
        log.info("WiFi configuration successfully synchronized and committed locally for CPE ID: [{}]", cpeId);

        var responseDto = wifiConfigurationMapper.toDTO(updatedWifiConfiguration);
        return new WifiConfigurationDTO(
                responseDto.cpeId(),
                responseDto.wifiBand(),
                responseDto.ssid(),
                responseDto.encryptionType(),
                cryptoService.decrypt(updatedWifiConfiguration.getPassword())
        );
    }

    private WifiConfiguration getWifiConfigurationEntity(String cpeId) {
        return wifiConfigurationRepository.findByCpeId(cpeId)
                .orElseThrow(() -> new CpeNotFoundException(
                        "WiFi configuration not found for CPE: " + cpeId
                ));
    }
}