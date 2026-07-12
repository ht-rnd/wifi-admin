package hr.ht.rnd.wifiadmin.service;

import hr.ht.rnd.wifiadmin.api.WifiConfiguration;
import hr.ht.rnd.wifiadmin.platform.WifiPlatformClient;
import hr.ht.rnd.wifiadmin.persistence.WifiConfigurationMapper;
import hr.ht.rnd.wifiadmin.persistence.WifiConfigurationRepository;
import org.springframework.stereotype.Service;

@Service
public class WifiService {
    private final WifiPlatformClient platformClient;
    private final WifiConfigurationRepository repository;
    private final WifiConfigurationMapper mapper;

    public WifiService(WifiPlatformClient platformClient, WifiConfigurationRepository repository,
                       WifiConfigurationMapper mapper) {
        this.platformClient = platformClient;
        this.repository = repository;
        this.mapper = mapper;
    }

    public WifiConfiguration get(String cpeId) {
        return repository.findById(cpeId)
                .map(mapper::toApi)
                .orElseThrow(() -> new CpeNotFoundException(cpeId));
    }

    public WifiConfiguration update(WifiConfiguration configuration) {
        var confirmed = platformClient.update(configuration);
        return mapper.toApi(repository.save(mapper.toEntity(confirmed)));
    }

    public WifiConfiguration synchronize(String cpeId) {
        var current = platformClient.get(cpeId);
        return mapper.toApi(repository.save(mapper.toEntity(current)));
    }
}
