package com.ht.wifiadmin.controller;

import com.ht.wifiadmin.inf.exception.handler.GlobalExceptionHandler;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.service.IWifiService;
import com.ht.wifiadmin.service.impl.WifiService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * REST API for WiFi parameters ({@code openapi/openapi.yaml}). A thin layer: it delegates to
 * {@link WifiService} and lets {@link GlobalExceptionHandler} translate failures to HTTP responses.
 */
@RestController
@Validated
@RequiredArgsConstructor
public class WifiController {

    private final IWifiService wifiService;

    /**
     * Returns the current WiFi configuration for a CPE — the REST binding for SOAP {@code getCpeID}.
     *
     * @param cpeId path variable identifying the CPE; must not be blank
     * @return the WiFi configuration (HTTP 200)
     */
    @GetMapping("/wifi-parameter/{cpeId}")
    public WifiConfigurationDto getWifiParameter(@PathVariable @NotBlank String cpeId) {
        return wifiService.getWifiParameter(cpeId);
    }

    /**
     * Applies a WiFi configuration — the REST binding for SOAP {@code updateCpeId} (replaces the whole
     * configuration, despite the name).
     *
     * @param configuration the desired configuration; structurally validated ({@code @Valid}) and then
     *                       checked against the cross-field business rules in the service layer
     * @return the configuration confirmed by the platform (HTTP 200)
     */
    @PutMapping("/wifi-parameter")
    public WifiConfigurationDto putWifiParameter(@Valid @RequestBody WifiConfigurationDto configuration) {
        return wifiService.updateWifiParameter(configuration);
    }
}
