package hr.ht.wifi_admin.service;

import hr.ht.wifi_admin.dto.WifiParameterRequest;
import hr.ht.wifi_admin.soap.WifiPlatformClient;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WifiParameterSoapService {

    private final WifiPlatformClient wifiPlatformClient;

    public WifiConfigurationType getParameters(String cpeId) {
        log.trace("Get WI-FI parameter data by CPE ID {}", cpeId);
        return wifiPlatformClient.getCpeId(cpeId);
    }

    public WifiConfigurationType updateParameters(WifiConfigurationType wifiConfigurationType) {
        log.debug("Update WI-FI parameter data by CPE ID {}", wifiConfigurationType.getCpeId());
        log.trace("Request model: {}", wifiConfigurationType);
        return wifiPlatformClient.updateCpeId(wifiConfigurationType);
    }

    public List<WifiConfigurationType> getParametersList(int numberOfCpes) {
        log.debug("Get first {} WI-FI parameters", numberOfCpes);
        List<WifiConfigurationType> parametersList = new ArrayList<>();
        for(int i = 1; i<=numberOfCpes; i++) {
            parametersList.add(getParameters("CPE_%03d".formatted(i)));
        }
        return parametersList;
    }


}
