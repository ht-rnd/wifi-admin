package hr.ht.wifiadmin.service;

import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.soap.WifiMapper;
import hr.ht.wifiadmin.soap.WifiPlatformClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Poslovna logika: validacija i prosljeđivanje na SOAP platformu. */
@Service
public class WifiParameterService {

    private static final Logger log = LoggerFactory.getLogger(WifiParameterService.class);

    private final WifiPlatformClient platformClient;
    private final WifiConfigurationValidator validator;

    public WifiParameterService(WifiPlatformClient platformClient, WifiConfigurationValidator validator) {
        this.platformClient = platformClient;
        this.validator = validator;
    }

    public WifiConfigurationDto getWifiParameter(String cpeId) {
        return WifiMapper.toDto(platformClient.getConfiguration(cpeId));
    }

    public WifiConfigurationDto updateWifiParameter(WifiConfigurationDto request) {
        WifiConfigurationDto normalized = validator.validateAndNormalize(request);
        log.info("Ažuriranje WiFi parametara: {}", normalized);
        return WifiMapper.toDto(platformClient.updateConfiguration(WifiMapper.toSoap(normalized)));
    }
}
