package hr.ht.wifiadmin.service;

import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.persistence.WifiConfigurationEntity;
import hr.ht.wifiadmin.persistence.WifiConfigurationRepository;
import hr.ht.wifiadmin.soap.WifiPlatformClient;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Poslovna logika WiFi parametara.
 *
 * <ul>
 *   <li><b>GET</b> čita iz lokalne baze. Ako CPE još nije u bazi, jednom ga dohvati s platforme i spremi.</li>
 *   <li><b>PUT</b> validira, promijeni konfiguraciju na platformi pa potvrđeno stanje spremi u bazu.</li>
 * </ul>
 * Platforma ostaje izvor istine: u bazu se uvijek sprema ono što je platforma vratila.
 */
@Service
public class WifiParameterService {

    private static final Logger log = LoggerFactory.getLogger(WifiParameterService.class);

    private final WifiPlatformClient platformClient;
    private final WifiConfigurationValidator validator;
    private final WifiConfigurationRepository repository;

    public WifiParameterService(WifiPlatformClient platformClient,
                                WifiConfigurationValidator validator,
                                WifiConfigurationRepository repository) {
        this.platformClient = platformClient;
        this.validator = validator;
        this.repository = repository;
    }

    public WifiConfigurationDto getWifiParameter(String cpeId) {
        return repository.findById(cpeId)
                .map(WifiConfigurationEntity::toDto)
                .orElseGet(() -> fetchFromPlatformAndStore(cpeId));
    }

    public WifiConfigurationDto updateWifiParameter(WifiConfigurationDto request) {
        WifiConfigurationDto normalized = validator.validateAndNormalize(request);
        log.info("Ažuriranje WiFi parametara: {}", normalized);
        return store(platformClient.updateConfiguration(normalized));
    }

    private WifiConfigurationDto fetchFromPlatformAndStore(String cpeId) {
        log.info("CPE {} nije u bazi, dohvaćam ga s platforme", cpeId);
        return store(platformClient.getConfiguration(cpeId));
    }

    private WifiConfigurationDto store(WifiConfigurationDto fromPlatform) {
        repository.save(WifiConfigurationEntity.from(fromPlatform, Instant.now()));
        return fromPlatform;
    }
}
