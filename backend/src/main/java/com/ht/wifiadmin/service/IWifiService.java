package com.ht.wifiadmin.service;

import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.inf.exception.InvalidWifiConfigException;
import com.ht.wifiadmin.inf.exception.PlatformException;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.model.dto.WifiConfigurationSummaryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Application service for reading and updating a CPE's WiFi configuration.
 *
 * <p>Implementations orchestrate the two back-ends — the Postgres read-cache and the platform SOAP client —
 * so callers (the REST controller, the nightly sync) stay unaware of where a value comes from: reads are
 * served from the store while fresh and re-fetched from the platform otherwise, and writes go to the
 * platform first (source of truth) before the confirmed state is written through to the store.
 *
 * @see com.ht.wifiadmin.service.impl.WifiService
 */
public interface IWifiService {

    /**
     * Lists the cached WiFi configurations as compact summaries (no password, with {@code lastSyncedAt}) for
     * the frontend table/cards, one page at a time. Does not call the platform (which has no "list" operation)
     * — returns whatever has been synced or fetched so far.
     *
     * @param pageable the page request (page number, size, sort)
     * @return a page of cached configuration summaries (possibly empty)
     */
    Page<WifiConfigurationSummaryDto> listWifiParameters(Pageable pageable);

    /**
     * Returns the current WiFi configuration for a CPE. Served from the store while the cached row is fresh;
     * a missing or stale row is transparently re-fetched from the platform via {@link #refreshFromPlatform}.
     *
     * @param cpeId identifier of the CPE to read (e.g. {@code CPE_001})
     * @return the current WiFi configuration
     * @throws CpeNotFoundException if the CPE is unknown on the platform (surfaces as HTTP 404)
     * @throws PlatformException    if the platform is unreachable, times out, or returns an unexpected fault (502)
     */
    WifiConfigurationDto getWifiParameter(String cpeId);

    /**
     * Validates the requested configuration, applies it on the platform (the source of truth), then writes the
     * platform-confirmed state through to the store.
     *
     * @param request the desired WiFi configuration; validated against the business rules before it is applied
     * @return the configuration as confirmed by the platform
     * @throws InvalidWifiConfigException if {@code request} violates a business rule (e.g. password vs. encryption; HTTP 400)
     * @throws CpeNotFoundException       if the CPE is unknown on the platform (404)
     * @throws PlatformException          if the platform is unreachable, times out, or returns an unexpected fault (502)
     */
    WifiConfigurationDto updateWifiParameter(WifiConfigurationDto request);

    /**
     * Fetches a CPE's configuration from the platform and refreshes its stored copy. Invoked on a cache miss
     * (from {@link #getWifiParameter}) and by the nightly sync to keep the store warm.
     *
     * @param cpeId identifier of the CPE to fetch
     * @return the freshly fetched configuration, now persisted with an updated sync timestamp
     * @throws CpeNotFoundException if the CPE is unknown on the platform (404)
     * @throws PlatformException    if the platform is unreachable, times out, or returns an unexpected fault (502)
     */
    WifiConfigurationDto refreshFromPlatform(String cpeId);
}
