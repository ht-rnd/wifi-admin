package hr.vviskov.wifiadmin.db;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiConfigurationStoreTest {

    @Mock
    private WifiConfigurationRepository repository;

    private PasswordEncryptor encryptor;
    private WifiConfigurationStore store;

    @BeforeEach
    void setUp() {
        encryptor = new PasswordEncryptor("d2lmaS1hZG1pbi1sb2NhbC1zZWNyZXQta2V5LTEyMzQ=");
        store = new WifiConfigurationStore(repository, encryptor);
    }

    @Test
    void findByIdReturnsEmptyWhenNotFound() {
        when(repository.findById("CPE_001")).thenReturn(Optional.empty());

        assertThat(store.findById("CPE_001")).isEmpty();
    }

    @Test
    void findByIdDecryptsPassword() {
        WifiConfigurationEntity entity = WifiConfigurationEntity.from(
                new WifiConfiguration("CPE_001", WifiBand.BAND_2_4_GHZ, "Home", EncryptionType.WPA2_PSK,
                        encryptor.encrypt("secret123")));
        when(repository.findById("CPE_001")).thenReturn(Optional.of(entity));

        WifiConfiguration result = store.findById("CPE_001").orElseThrow();

        assertThat(result.password()).isEqualTo("secret123");
    }

    @Test
    void findByIdHandlesNullPassword() {
        WifiConfigurationEntity entity = WifiConfigurationEntity.from(
                new WifiConfiguration("CPE_003", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null));
        when(repository.findById("CPE_003")).thenReturn(Optional.of(entity));

        WifiConfiguration result = store.findById("CPE_003").orElseThrow();

        assertThat(result.password()).isNull();
    }

    @Test
    void saveEncryptsPasswordBeforePersisting() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_001", WifiBand.BAND_2_4_GHZ, "Home", EncryptionType.WPA2_PSK, "secret");

        store.save(config);

        ArgumentCaptor<WifiConfigurationEntity> captor = ArgumentCaptor.forClass(WifiConfigurationEntity.class);
        verify(repository).save(captor.capture());

        String savedPassword = captor.getValue().getPassword();
        assertThat(savedPassword).isNotEqualTo("secret");
        assertThat(encryptor.decrypt(savedPassword)).isEqualTo("secret");
    }

    @Test
    void saveHandlesNullPassword() {
        WifiConfiguration config = new WifiConfiguration(
                "CPE_003", WifiBand.BAND_2_4_GHZ, "Guest", EncryptionType.OPEN, null);

        store.save(config);

        ArgumentCaptor<WifiConfigurationEntity> captor = ArgumentCaptor.forClass(WifiConfigurationEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isNull();
    }

    @Test
    void findCpeIdsDelegatesToRepository() {
        when(repository.findCpeIds(3)).thenReturn(List.of("CPE_001", "CPE_002", "CPE_003"));

        List<String> result = store.findCpeIds(3);

        assertThat(result).containsExactly("CPE_001", "CPE_002", "CPE_003");
    }
}
