package hr.ht.rnd.wifiadmin.api;

import hr.ht.rnd.wifiadmin.service.WifiService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
public class WifiController {
    private final WifiService wifiService;

    public WifiController(WifiService wifiService) {
        this.wifiService = wifiService;
    }

    @GetMapping("/{cpeId}")
    public ResponseEntity<WifiConfiguration> get(@PathVariable @NotBlank String cpeId) {
        return ResponseEntity.ok(wifiService.get(cpeId));
    }

    @PutMapping
    public ResponseEntity<WifiConfiguration> update(@Valid @RequestBody WifiConfiguration configuration) {
        return ResponseEntity.ok(wifiService.update(configuration));
    }
}
