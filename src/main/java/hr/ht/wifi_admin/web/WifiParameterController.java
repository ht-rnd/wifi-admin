package hr.ht.wifi_admin.web;

import hr.ht.wifi_admin.dto.WifiParameterRequest;
import hr.ht.wifi_admin.dto.WifiParameterResponse;
import hr.ht.wifi_admin.service.WifiConfigurationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/wifi-parameter")
@RequiredArgsConstructor
public class WifiParameterController {

    private final WifiConfigurationService wifiConfigurationService;

    @GetMapping("/{cpeId}")
    public WifiParameterResponse getWifiParameter(@PathVariable String cpeId) {
        log.debug("Get WI-FI parameters for CPE ID {}", cpeId);
        return wifiConfigurationService.findByCpeId(cpeId);
    }

    @PutMapping
    public WifiParameterResponse putWifiParameter(@RequestBody @Validated WifiParameterRequest request) {
        log.debug("Update WI-FI parameters for CPE ID {}", request.cpeId());
        return wifiConfigurationService.updateByCpeId(request);
    }
}