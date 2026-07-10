package com.ht.wifiadmin.service.impl;

import com.ht.wifiadmin.inf.config.CacheProperties;
import com.ht.wifiadmin.model.mapper.WifiMapper;
import com.ht.wifiadmin.model.mapper.WifiPersistenceMapper;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.model.dto.WifiConfigurationSummaryDto;
import com.ht.wifiadmin.model.jpa.WifiConfigEntity;
import com.ht.wifiadmin.repository.WifiConfigRepository;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import com.ht.wifiadmin.service.IWifiService;
import com.ht.wifiadmin.service.impl.validator.WifiConfigValidator;
import com.ht.wifiadmin.soap.WifiPlatformSoapClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Application service for WiFi parameters, and the single thing the REST layer depends on.
 *
 * <p>Reads are served from the local store (cache-aside): a fresh row is returned straight from the
 * database, a missing or stale one (older than {@code app.cache.max-age}) is re-fetched from the platform
 * and stored. Writes go to the platform first (source of truth) and are then written through to the store.
 * The nightly {@link PlatformSyncService} calls {@link #refreshFromPlatform(String)} to keep it warm.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WifiService implements IWifiService {

    private final WifiPlatformSoapClient platformClient;
    private final WifiConfigValidator validator;
    private final WifiMapper mapper;
    private final WifiConfigRepository repository;
    private final WifiPersistenceMapper persistenceMapper;
    private final CacheProperties cacheProperties;

    /**
     * {@inheritDoc}
     *
     * <p>Lists straight from the store — no platform call (the platform has no "list" operation). Mapped to
     * summaries so the password never leaves the store for the list view.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<WifiConfigurationSummaryDto> listWifiParameters(Pageable pageable) {
        Page<WifiConfigurationSummaryDto> page = repository.findAll(pageable).map(persistenceMapper::toSummary);
        log.info("GET wifi-parameter list — page {} ({} of {} CPE(s))",
                page.getNumber(), page.getNumberOfElements(), page.getTotalElements());
        return page;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Cache-aside: returns the stored row when {@link #isFresh fresh}, otherwise delegates to
     * {@link #refreshFromPlatform}.
     */
    @Override
    @Transactional
    public WifiConfigurationDto getWifiParameter(String cpeId) {
        log.info("GET wifi-parameter: cpeId={} — checking read-cache", cpeId);
        Optional<WifiConfigEntity> cached = repository.findById(cpeId);

        if (cached.isPresent() && isFresh(cached.get())) {
            WifiConfigEntity entity = cached.get();
            WifiConfigurationDto dto = persistenceMapper.toDto(entity);
            log.info("Cache HIT: cpeId={} served from store (lastSynced={}) -> {}", cpeId, entity.getLastSyncedAt(), dto);
            return dto;
        }

        log.info("Cache {}: cpeId={} — falling back to platform",
                cached.isPresent() ? "STALE" : "MISS", cpeId);
        return refreshFromPlatform(cpeId);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Write-through: the config is validated, applied on the platform, and only the confirmed result is
     * persisted — a platform failure leaves the store untouched.
     */
    @Override
    @Transactional
    public WifiConfigurationDto updateWifiParameter(WifiConfigurationDto request) {
        log.info("PUT wifi-parameter: cpeId={} — validating request {}", request.cpeId(), request);
        validator.validate(request);
        log.debug("Validation passed for cpeId={} — sending update to platform (SOAP updateCpeId)", request.cpeId());

        WifiConfigurationType applied = platformClient.updateCpe(mapper.toPlatform(request));
        WifiConfigurationDto confirmed = mapper.toDto(applied);
        log.info("Platform confirmed update for cpeId={} -> {} — writing through to store", request.cpeId(), confirmed);

        WifiConfigurationDto stored = store(confirmed);
        log.info("PUT complete: cpeId={} persisted", stored.cpeId());
        return stored;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Fetches from the platform via {@link WifiPlatformSoapClient} and {@link #store stores} the result
     * with a refreshed sync timestamp.
     */
    @Override
    @Transactional
    public WifiConfigurationDto refreshFromPlatform(String cpeId) {
        log.info("Fetching cpeId={} from platform (SOAP getCpeID)", cpeId);
        WifiConfigurationType platform = platformClient.getCpe(cpeId);
        WifiConfigurationDto dto = mapper.toDto(platform);
        log.info("Platform returned cpeId={} -> {}", cpeId, dto);
        return store(dto);
    }

    private WifiConfigurationDto store(WifiConfigurationDto dto) {
        WifiConfigEntity entity = persistenceMapper.toEntity(dto);
        Instant now = Instant.now();
        entity.setLastSyncedAt(now);
        entity.setUpdatedAt(now);
        WifiConfigEntity saved = repository.save(entity);
        log.debug("Stored cpeId={} in read-cache (lastSynced={})", saved.getCpeId(), now);
        return persistenceMapper.toDto(saved);
    }

    private boolean isFresh(WifiConfigEntity entity) {
        return entity.getLastSyncedAt().isAfter(Instant.now().minus(cacheProperties.maxAge()));
    }
}
