package ht.wifiadmin.matteozovic.wifadmin.service;

import ht.wifiadmin.matteozovic.wifadmin.persistence.WiFiEntityMapper;
import ht.wifiadmin.matteozovic.wifadmin.persistence.entity.WiFiConfigurationEntity;
import ht.wifiadmin.matteozovic.wifadmin.persistence.repository.WiFiConfigurationRepository;

import ht.wifiadmin.matteozovic.wifadmin.wraper.client.SOAPClient;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.WiFiBand;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;



public class WiFiConfigurationServiceTest {
    private final SOAPClient soapClient=Mockito.mock(SOAPClient.class);
    private final WiFiConfigurationRepository repository=Mockito.mock(WiFiConfigurationRepository.class);
    private final WiFiEntityMapper wiFiEntityMapper=new WiFiEntityMapper();
    private final WiFiConfigurationService service=new WiFiConfigurationService(soapClient,repository,wiFiEntityMapper);

    @Test
    void getFromDatabaseShouldReturnSavedConfiguration() {
        WiFiConfigurationEntity entity = new WiFiConfigurationEntity(
                "CPE_001",
                WiFiBand.BAND_2_4_GHZ,
                "Office-2G",
                Encryption.WPA2_PSK,
                "seed-wifi-01",
                Instant.now()
        );
        Mockito.when(repository.findById("CPE_001")).thenReturn(Optional.of(entity));


        WiFiConfigurationResponse result = service.getConfigurationFromDB("CPE_001");

        assertThat(result.cpeId()).isEqualTo("CPE_001");
        assertThat(result.wifiBand()).isEqualTo(WiFiBand.BAND_2_4_GHZ);
        assertThat(result.ssid()).isEqualTo("Office-2G");
        assertThat(result.encryptionType()).isEqualTo(Encryption.WPA2_PSK);
        assertThat(result.password()).isEqualTo("seed-wifi-01");

        Mockito.verify(repository).findById("CPE_001");
        Mockito.verify(repository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void getFromDatabaseShouldThrow404WhenCpeIsMissing() {
        assertThatThrownBy(() -> service.getConfigurationFromDB("CPE_999"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }
    @Test
    void saveOrUpdateShouldSaveNewEntityWhenCpeDoesNotExist() {
        WiFiConfigurationResponse response = new WiFiConfigurationResponse(
                "CPE_001",
                WiFiBand.BAND_2_4_GHZ,
                "Office-2G",
                Encryption.WPA2_PSK,
                "seed-wifi-01"
        );

        Mockito.when(repository.findById("CPE_001"))
                .thenReturn(Optional.empty());

        Mockito.when(repository.save(Mockito.any(WiFiConfigurationEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.saveConfigurationInDB(response);

        Mockito.verify(repository).findById("CPE_001");

        Mockito.verify(repository).save(Mockito.argThat(entity ->
                entity.getCpeId().equals("CPE_001")
                        && entity.getWiFiBand() == WiFiBand.BAND_2_4_GHZ
                        && entity.getSsid().equals("Office-2G")
                        && entity.getEncryption() == Encryption.WPA2_PSK
                        && entity.getPassword().equals("seed-wifi-01")
                        && entity.getLastSync() != null
        ));
    }

    @Test
    void saveOrUpdateShouldUpdateExistingEntity() {
        WiFiConfigurationEntity existingEntity = new WiFiConfigurationEntity(
                "CPE_001",
                WiFiBand.BAND_2_4_GHZ,
                "Office-2G",
                Encryption.WPA2_PSK,
                "oldPassword",
                Instant.now()
        );
        WiFiConfigurationResponse response = new WiFiConfigurationResponse(
                "CPE_001",
                WiFiBand.BAND_5_GHZ,
                "Office-5G",
                Encryption.WPA3_SAE,
                "seed-wifi-01"
        );

        Mockito.when(repository.findById("CPE_001"))
                .thenReturn(Optional.of(existingEntity));

        Mockito.when(repository.save(Mockito.any(WiFiConfigurationEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.saveConfigurationInDB(response);

        Mockito.verify(repository).findById("CPE_001");

        Mockito.verify(repository).save(Mockito.argThat(entity ->
                entity.getCpeId().equals("CPE_001")
                        && entity.getWiFiBand() == WiFiBand.BAND_5_GHZ
                        && entity.getSsid().equals("Office-5G")
                        && entity.getEncryption() == Encryption.WPA3_SAE
                        && entity.getPassword().equals("seed-wifi-01")
                        && entity.getLastSync() != null
        ));
    }
    @Test
    void getFromPlatformAndSaveShouldCallSoapClientAndStoreResponse() {
        WiFiConfigurationResponse soapResponse = new WiFiConfigurationResponse(
                "CPE_001",
                WiFiBand.BAND_2_4_GHZ,
                "Office-2G",
                Encryption.WPA2_PSK,
                "seed-wifi-01"
        );

        Mockito.when(soapClient.getWiFiConfiguration("CPE_001"))
                .thenReturn(soapResponse);

        Mockito.when(repository.findById("CPE_001"))
                .thenReturn(Optional.empty());

        Mockito.when(repository.save(Mockito.any(WiFiConfigurationEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        WiFiConfigurationResponse result =
                service.getConfigurationFromPlatform("CPE_001");

        assertThat(result).isEqualTo(soapResponse);

        Mockito.verify(soapClient).getWiFiConfiguration("CPE_001");
        Mockito.verify(repository).findById("CPE_001");
        Mockito.verify(repository).save(Mockito.any(WiFiConfigurationEntity.class));
    }


}
