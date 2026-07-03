package hr.ht.wifi_admin.service;

import hr.ht.wifi_admin.dto.WifiParameterRequest;
import hr.ht.wifi_admin.dto.WifiParameterResponse;
import hr.ht.wifi_admin.entity.WifiConfigurationEntity;
import hr.ht.wifi_admin.exception.NotFoundException;
import hr.ht.wifi_admin.mapper.WifiConfigurationMapper;
import hr.ht.wifi_admin.repository.WifiConfigurationRepository;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WifiConfigurationService {

    @Value("${wifi-admin.sync.cpe-number}")
    private Integer numberOfCpes;

    private final WifiConfigurationRepository repository;

    private final WifiParameterSoapService wifiParameterSoapService;

    private final WifiConfigurationMapper wifiConfigurationMapper;

    private final PasswordEncryptionService passwordEncryptionService;

    public WifiParameterResponse findByCpeId(String cpeId) {
        log.debug("Finding WI-FI parameters by CPE ID {}", cpeId);
        WifiConfigurationEntity entity = repository.findByCpeId(cpeId)
                .orElseThrow(() -> new NotFoundException("WiFi configuration not found for cpeId: " + cpeId));
        return wifiConfigurationMapper.entityToResponse(entity, passwordEncryptionService);
    }

    public WifiParameterResponse updateByCpeId(WifiParameterRequest request) {
        log.debug("Updating WI-FI parameters with CPE ID {}", request.cpeId());
        log.trace("Request DTO: {}", request);
        wifiParameterSoapService.updateParameters(wifiConfigurationMapper.requestToSoap(request));
        WifiConfigurationEntity entity = repository.findByCpeId(request.cpeId())
                .orElseThrow(() -> new NotFoundException("WiFi configuration not found for cpeId: " + request.cpeId()));
        wifiConfigurationMapper.updateEntityFromRequest(request, entity, passwordEncryptionService);
        return wifiConfigurationMapper.entityToResponse(repository.save(entity), passwordEncryptionService);
    }

    public WifiParameterResponse updateOrSaveByCpeId(WifiParameterRequest request) {
        log.debug("Updating or saving WI-IF parameters with CPE ID {}", request);
        log.trace("Request DTO: {}", request);
        WifiConfigurationEntity entity = repository.findByCpeId(request.cpeId())
                .orElseGet(() -> WifiConfigurationEntity.builder().cpeId(request.cpeId()).build());
        wifiConfigurationMapper.updateEntityFromRequest(request, entity, passwordEncryptionService);
        return wifiConfigurationMapper.entityToResponse(repository.save(entity), passwordEncryptionService);
    }

    public void sync() {
        log.debug("Sync DB with SOAP data");
        List<WifiConfigurationType> configurationTypes = wifiParameterSoapService.getParametersList(numberOfCpes);
        configurationTypes.forEach(ct -> {
            updateOrSaveByCpeId(wifiConfigurationMapper.soapToRequest(ct));
        });
    }


}
