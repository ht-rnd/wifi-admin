package hr.ht.rnd.wifiadmin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import hr.ht.rnd.wifiadmin.api.EncryptionType;
import hr.ht.rnd.wifiadmin.api.WifiBand;
import hr.ht.rnd.wifiadmin.persistence.WifiConfigurationEntity;
import hr.ht.rnd.wifiadmin.persistence.WifiConfigurationMapper;
import hr.ht.rnd.wifiadmin.persistence.WifiConfigurationRepository;
import hr.ht.rnd.wifiadmin.platform.WifiPlatformClient;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WifiServiceTests {
    private final WifiPlatformClient platformClient = mock(WifiPlatformClient.class);
    private final WifiConfigurationRepository repository = mock(WifiConfigurationRepository.class);
    private final WifiConfigurationMapper mapper = new WifiConfigurationMapper(
            Clock.fixed(Instant.parse("2026-07-12T20:00:00Z"), ZoneOffset.UTC));
    private WifiService service;

    @BeforeEach
    void setUp() {
        service = new WifiService(platformClient, repository, mapper);
    }

    @Test
    void getReadsConfigurationFromDatabaseWithoutCallingPlatform() {
        var entity = new WifiConfigurationEntity("CPE_001", WifiBand.BAND_5_GHZ, "Stored",
                EncryptionType.WPA3_SAE, "stored-password", Instant.now());
        when(repository.findById("CPE_001")).thenReturn(Optional.of(entity));

        var result = service.get("CPE_001");

        assertThat(result.ssid()).isEqualTo("Stored");
        verifyNoInteractions(platformClient);
    }

    @Test
    void getReturnsNotFoundWhenConfigurationIsNotStored() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("missing"))
                .isInstanceOf(CpeNotFoundException.class)
                .hasMessageContaining("missing");
    }
}
