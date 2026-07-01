package com.example.wifiadmin.controller;

import com.example.wifiadmin.dto.WifiConfiguration;
import com.example.wifiadmin.service.WifiAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wifi-parameter")
@RequiredArgsConstructor
@Slf4j
public class WifiParameterController {

    private final WifiAdminService wifiAdminService;

    /**
     * Dohvati WiFi parametre za CPE
     * GET /wifi-parameter/{cpeId}
     */
    @GetMapping("/{cpeId}")
    public ResponseEntity<WifiConfiguration> getWifiParameter(@PathVariable String cpeId) {
        log.debug("GET /wifi-parameter/{} - Zahtjev za dohvat konfiguracije", cpeId);
        WifiConfiguration configuration = wifiAdminService.getWifiConfiguration(cpeId);
        return ResponseEntity.ok(configuration);
    }

    /**
     * Ažuriraj WiFi parametre CPE-a
     * PUT /wifi-parameter
     */
    @PutMapping
    public ResponseEntity<WifiConfiguration> putWifiParameter(
            @Valid @RequestBody WifiConfiguration configuration) {
        log.debug("PUT /wifi-parameter - Zahtjev za ažuriranje konfiguracije CPE ID: {}", configuration.getCpeId());
        WifiConfiguration updatedConfiguration = wifiAdminService.updateWifiConfiguration(configuration);
        return ResponseEntity.ok(updatedConfiguration);
    }
}
