package hr.ht.rnd.wifiadmin.service;

import hr.ht.rnd.wifiadmin.api.WifiConfiguration;
import hr.ht.rnd.wifiadmin.platform.WifiPlatformClient;
import org.springframework.stereotype.Service;

@Service
public class WifiService {
    private final WifiPlatformClient platformClient;

    public WifiService(WifiPlatformClient platformClient) {
        this.platformClient = platformClient;
    }

    public WifiConfiguration get(String cpeId) {
        return platformClient.get(cpeId);
    }

    public WifiConfiguration update(WifiConfiguration configuration) {
        return platformClient.update(configuration);
    }
}
