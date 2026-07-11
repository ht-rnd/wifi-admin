package hr.vviskov.wifiadmin.web;

import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.service.WifiService;
import hr.vviskov.wifiadmin.web.generated.api.WiFiApi;
import hr.vviskov.wifiadmin.web.generated.model.WifiConfigurationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WifiController implements WiFiApi {

    private final WifiService service;
    private final WifiWebMapper mapper;

    @Override
    public ResponseEntity<WifiConfigurationDto> getWifiParameter(String cpeId) {
        WifiConfiguration configuration = service.getConfiguration(cpeId);
        return ResponseEntity.ok(mapper.toDto(configuration));
    }

    @Override
    public ResponseEntity<WifiConfigurationDto> putWifiParameter(WifiConfigurationDto wifiConfigurationDto) {
        WifiConfiguration updated = service.updateConfiguration(mapper.toDomain(wifiConfigurationDto));
        return ResponseEntity.ok(mapper.toDto(updated));
    }
}
