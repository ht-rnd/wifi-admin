package hr.telekom.wifi.service;

import hr.telekom.wifi.domain.EncryptionType;
import hr.telekom.wifi.domain.WifiBand;
import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.persistence.WifiConfigurationStore;
import hr.telekom.wifi.soap.WifiPlatformClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseWifiConfigurationReaderTest {

    @Mock
    WifiConfigurationStore store;
    @Mock
    WifiPlatformClient platformClient;
    @InjectMocks
    DatabaseWifiConfigurationReader reader;

    private static final WifiConfiguration CONFIG = new WifiConfiguration(
            "CPE_001", WifiBand.BAND_2_4_GHZ, "Office", EncryptionType.WPA2_PSK, "pw");

    @Test
    void cacheHitReturnsStoredValueWithoutCallingPlatform() {
        when(store.findByCpeId("CPE_001")).thenReturn(Optional.of(CONFIG));

        WifiConfiguration result = reader.read("CPE_001");

        assertThat(result).isEqualTo(CONFIG);
        verify(platformClient, never()).getConfiguration(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void cacheMissFetchesFromPlatformAndPersists() {
        when(store.findByCpeId("CPE_001")).thenReturn(Optional.empty());
        when(platformClient.getConfiguration("CPE_001")).thenReturn(CONFIG);
        when(store.save(CONFIG)).thenReturn(CONFIG);

        WifiConfiguration result = reader.read("CPE_001");

        assertThat(result).isEqualTo(CONFIG);
        verify(store).save(CONFIG);
    }

    @Test
    void onUpdatedWritesThroughToStore() {
        reader.onUpdated(CONFIG);
        verify(store).save(CONFIG);
    }
}
