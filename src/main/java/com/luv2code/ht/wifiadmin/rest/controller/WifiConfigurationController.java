package com.luv2code.ht.wifiadmin.rest.controller;

import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.service.WifiConfigurationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wifi-parameter")
@RequiredArgsConstructor
@Validated
public class WifiConfigurationController {

    private final WifiConfigurationService wifiConfigurationService;

    @GetMapping("/{cpeId}")
    public WifiConfigurationDTO getWifiParameter(@PathVariable String cpeId) {
        return wifiConfigurationService.getWifiConfiguration(cpeId);
    }

    @PutMapping
    public WifiConfigurationDTO updateWifiParameter(@Valid @RequestBody WifiConfigurationDTO wifiConfigurationDTO) {
        return wifiConfigurationService.updateWifiConfiguration(wifiConfigurationDTO);
    }
}