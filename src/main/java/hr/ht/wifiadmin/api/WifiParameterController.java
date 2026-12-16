package hr.ht.wifiadmin.api;

import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.service.WifiParameterService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API prema openapi/openapi.yaml. */
@RestController
@RequestMapping(path = "/wifi-parameter", produces = MediaType.APPLICATION_JSON_VALUE)
public class WifiParameterController {

    private final WifiParameterService service;

    public WifiParameterController(WifiParameterService service) {
        this.service = service;
    }

    /** operationId: getWifiParameter */
    @GetMapping("/{cpeId}")
    public WifiConfigurationDto getWifiParameter(@PathVariable String cpeId) {
        return service.getWifiParameter(cpeId);
    }

    /** operationId: putWifiParameter */
    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public WifiConfigurationDto putWifiParameter(@Valid @RequestBody WifiConfigurationDto configuration) {
        return service.updateWifiParameter(configuration);
    }
}
