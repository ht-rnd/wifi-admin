package hr.telekom.wifi_admin.api;

import hr.telekom.wifi_admin.api.dto.WifiConfigurationRequest;
import hr.telekom.wifi_admin.api.dto.WifiConfigurationResponse;
import hr.telekom.wifi_admin.application.WifiParameterService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/wifi-parameter")
public class WifiParameterController {

    private final WifiParameterService service;

    public WifiParameterController(WifiParameterService service) {
        this.service = service;
    }

    @GetMapping("/{cpeId}")
    public ResponseEntity<WifiConfigurationResponse> getWifiParameter(
            @PathVariable @NotBlank @Size(max = 80) String cpeId
    ) {
        return ResponseEntity.ok(service.getWifiParameter(cpeId));
    }

    @GetMapping
    public ResponseEntity<Page<WifiConfigurationResponse>> getWifiParameters(Pageable pageable) {
        return ResponseEntity.ok(service.getWifiParameters(pageable));
    }

    @PutMapping
    public ResponseEntity<WifiConfigurationResponse> putWifiParameter(
            @Valid @RequestBody WifiConfigurationRequest request
    ) {
        return ResponseEntity.ok(service.updateWifiParameter(request));
    }
}
