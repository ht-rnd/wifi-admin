package com.ht.wifiadmin.controller;

import com.ht.wifiadmin.model.dto.PageResponse;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.model.dto.WifiConfigurationSummaryDto;
import com.ht.wifiadmin.service.IWifiService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Version {@code 2.0} of the WiFi parameter API, secured with JWT + RBAC (ADMIN = GET + PUT, VIEWER = GET) —
 * see {@code SecurityConfig}. Resolved URLs: {@code GET /2.0/wifi-parameter} (list),
 * {@code GET /2.0/wifi-parameter/{cpeId}} and {@code PUT /2.0/wifi-parameter}, using Spring Boot 4's native
 * API versioning ({@code version} attribute + the resolver in {@code WebConfig}).
 *
 * <p>This is purely a new access path: it reuses the exact same {@link IWifiService} bean and
 * {@link WifiConfigurationDto} as the legacy controller — no duplicated business logic, no v2-specific DTOs.
 */
@RestController
@RequestMapping("/{version}/wifi-parameter")
@Validated
@RequiredArgsConstructor
public class WifiControllerV2 {

    private final IWifiService wifiService;

    /**
     * Lists cached WiFi configurations as summaries — {@code cpeId, wifiBand, ssid, encryptionType,
     * lastSyncedAt} (no password) — for the frontend table/cards (ADMIN or VIEWER), paginated. Served from the
     * local store. Standard Spring paging query params apply: {@code ?page=0&size=20&sort=cpeId}.
     *
     * @param pageable the page request (defaults: page 0, size 20, sorted by {@code cpeId})
     * @return a page of cached WiFi configuration summaries (HTTP 200)
     */
    @GetMapping(version = "2.0")
    public PageResponse<WifiConfigurationSummaryDto> listWifiParameters(
            @PageableDefault(size = 20, sort = "cpeId") Pageable pageable) {
        return PageResponse.from(wifiService.listWifiParameters(pageable));
    }

    /**
     * Returns a CPE's WiFi configuration (ADMIN or VIEWER).
     *
     * @param cpeId path variable identifying the CPE; must not be blank
     * @return the WiFi configuration (HTTP 200)
     */
    @GetMapping(path = "/{cpeId}", version = "2.0")
    public WifiConfigurationDto getWifiParameter(@PathVariable @NotBlank String cpeId) {
        return wifiService.getWifiParameter(cpeId);
    }

    /**
     * Applies a WiFi configuration (ADMIN only).
     *
     * @param configuration the desired configuration; structurally validated and business-rule checked in the service
     * @return the configuration confirmed by the platform (HTTP 200)
     */
    @PutMapping(version = "2.0")
    public WifiConfigurationDto putWifiParameter(@Valid @RequestBody WifiConfigurationDto configuration) {
        return wifiService.updateWifiParameter(configuration);
    }
}
