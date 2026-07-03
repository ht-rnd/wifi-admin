package hr.ht.wifi_admin.service;

import hr.ht.wifi_admin.dto.WifiParameterRequest;
import hr.ht.wifi_admin.dto.WifiParameterResponse;
import hr.ht.wifi_admin.entity.WifiConfigurationEntity;
import hr.ht.wifi_admin.enumeration.Encryption;
import hr.ht.wifi_admin.enumeration.WifiBand;
import hr.ht.wifi_admin.exception.NotFoundException;
import hr.ht.wifi_admin.mapper.WifiConfigurationMapper;
import hr.ht.wifi_admin.repository.WifiConfigurationRepository;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WifiConfigurationServiceTest {

    private static final String CPE_ID = "CPE_001";

    @Mock
    private WifiConfigurationRepository repository;

    @Mock
    private WifiParameterSoapService wifiParameterSoapService;

    @Mock
    private WifiConfigurationMapper wifiConfigurationMapper;

    @Mock
    private PasswordEncryptionService passwordEncryptionService;

    @InjectMocks
    private WifiConfigurationService wifiConfigurationService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(wifiConfigurationService, "numberOfCpes", 2);
    }

    private WifiConfigurationEntity entity() {
        return WifiConfigurationEntity.builder()
                .id(UUID.randomUUID())
                .cpeId(CPE_ID)
                .wifiBand(WifiBand.BAND_2_4_GHZ)
                .ssid("Office-2G")
                .encryptionType(Encryption.WPA2_PSK)
                .password("encrypted-password")
                .build();
    }

    private WifiParameterRequest request() {
        return new WifiParameterRequest(CPE_ID, WifiBand.BAND_2_4_GHZ, "Office-2G", Encryption.WPA2_PSK, "plain-password");
    }

    private WifiParameterResponse response() {
        return new WifiParameterResponse(CPE_ID, WifiBand.BAND_2_4_GHZ, "Office-2G", Encryption.WPA2_PSK, "plain-password");
    }

    // ---------- findByCpeId ----------

    @Test
    void findByCpeId_whenCpeExists_returnsResponse() {
        WifiConfigurationEntity entity = entity();
        WifiParameterResponse expected = response();
        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.of(entity));
        when(wifiConfigurationMapper.entityToResponse(entity, passwordEncryptionService)).thenReturn(expected);

        WifiParameterResponse actual = wifiConfigurationService.findByCpeId(CPE_ID);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void findByCpeId_whenCpeDoesNotExist_throwsNotFoundException() {
        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> wifiConfigurationService.findByCpeId(CPE_ID));
    }

    // ---------- updateByCpeId ----------

    @Test
    void updateByCpeId_whenCpeExists_updatesAndReturnsResponse() {
        WifiParameterRequest request = request();
        WifiConfigurationType soapType = new WifiConfigurationType();
        WifiConfigurationEntity entity = entity();
        WifiConfigurationEntity savedEntity = entity();
        WifiParameterResponse expected = response();

        when(wifiConfigurationMapper.requestToSoap(request)).thenReturn(soapType);
        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(savedEntity);
        when(wifiConfigurationMapper.entityToResponse(savedEntity, passwordEncryptionService)).thenReturn(expected);

        WifiParameterResponse actual = wifiConfigurationService.updateByCpeId(request);

        assertThat(actual).isEqualTo(expected);
        verify(wifiParameterSoapService).updateParameters(soapType);
        verify(wifiConfigurationMapper).updateEntityFromRequest(request, entity, passwordEncryptionService);
    }

    @Test
    void updateByCpeId_whenCpeDoesNotExist_throwsNotFoundException() {
        WifiParameterRequest request = request();
        when(wifiConfigurationMapper.requestToSoap(request)).thenReturn(new WifiConfigurationType());
        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> wifiConfigurationService.updateByCpeId(request));
        verify(repository, never()).save(any());
    }

    @Test
    void updateByCpeId_whenPlatformCallFailsUnexpectedly_propagatesException() {
        WifiParameterRequest request = request();
        WifiConfigurationType soapType = new WifiConfigurationType();
        when(wifiConfigurationMapper.requestToSoap(request)).thenReturn(soapType);
        when(wifiParameterSoapService.updateParameters(soapType))
                .thenThrow(new RuntimeException("Unexpected platform failure"));

        assertThrows(RuntimeException.class, () -> wifiConfigurationService.updateByCpeId(request));
        verify(repository, never()).findByCpeId(any());
    }

    // ---------- updateOrSaveByCpeId ----------

    @Test
    void updateOrSaveByCpeId_whenCpeExists_updatesExistingEntity() {
        WifiParameterRequest request = request();
        WifiConfigurationEntity entity = entity();
        WifiConfigurationEntity savedEntity = entity();
        WifiParameterResponse expected = response();

        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(savedEntity);
        when(wifiConfigurationMapper.entityToResponse(savedEntity, passwordEncryptionService)).thenReturn(expected);

        WifiParameterResponse actual = wifiConfigurationService.updateOrSaveByCpeId(request);

        assertThat(actual).isEqualTo(expected);
        verify(wifiConfigurationMapper).updateEntityFromRequest(request, entity, passwordEncryptionService);
    }

    @Test
    void updateOrSaveByCpeId_whenCpeDoesNotExist_createsNewEntity() {
        WifiParameterRequest request = request();
        WifiConfigurationEntity savedEntity = entity();
        WifiParameterResponse expected = response();
        ArgumentCaptor<WifiConfigurationEntity> entityCaptor = ArgumentCaptor.forClass(WifiConfigurationEntity.class);

        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.empty());
        when(repository.save(any())).thenReturn(savedEntity);
        when(wifiConfigurationMapper.entityToResponse(savedEntity, passwordEncryptionService)).thenReturn(expected);

        WifiParameterResponse actual = wifiConfigurationService.updateOrSaveByCpeId(request);

        assertThat(actual).isEqualTo(expected);
        verify(wifiConfigurationMapper).updateEntityFromRequest(eq(request), entityCaptor.capture(), eq(passwordEncryptionService));
        assertThat(entityCaptor.getValue().getCpeId()).isEqualTo(CPE_ID);
    }

    @Test
    void updateOrSaveByCpeId_whenSaveFailsUnexpectedly_propagatesException() {
        // Represents an unhandled persistence failure that GlobalExceptionHandler's
        // catch-all turns into a 500 response.
        WifiParameterRequest request = request();
        WifiConfigurationEntity entity = entity();
        when(repository.findByCpeId(CPE_ID)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenThrow(new RuntimeException("Database is unavailable"));

        assertThrows(RuntimeException.class, () -> wifiConfigurationService.updateOrSaveByCpeId(request));
    }

    // ---------- sync ----------

    @Test
    void sync_whenPlatformReturnsCpes_upsertsEachOne() {
        WifiConfigurationType soapType1 = new WifiConfigurationType();
        soapType1.setCpeId("CPE_001");
        WifiConfigurationType soapType2 = new WifiConfigurationType();
        soapType2.setCpeId("CPE_002");

        WifiParameterRequest request1 = new WifiParameterRequest("CPE_001", WifiBand.BAND_2_4_GHZ, "Office-2G", Encryption.WPA2_PSK, "pwd1");
        WifiParameterRequest request2 = new WifiParameterRequest("CPE_002", WifiBand.BAND_5_GHZ, "Office-5G", Encryption.WPA2_PSK, "pwd2");

        when(wifiParameterSoapService.getParametersList(2)).thenReturn(List.of(soapType1, soapType2));
        when(wifiConfigurationMapper.soapToRequest(soapType1)).thenReturn(request1);
        when(wifiConfigurationMapper.soapToRequest(soapType2)).thenReturn(request2);
        when(repository.findByCpeId(any())).thenReturn(Optional.empty());
        when(repository.save(any())).thenReturn(entity());
        when(wifiConfigurationMapper.entityToResponse(any(), eq(passwordEncryptionService))).thenReturn(response());

        wifiConfigurationService.sync();

        verify(repository, times(2)).save(any());
    }

    @Test
    void sync_whenPlatformCallFailsUnexpectedly_propagatesException() {
        when(wifiParameterSoapService.getParametersList(2))
                .thenThrow(new RuntimeException("Unexpected platform failure"));

        assertThrows(RuntimeException.class, () -> wifiConfigurationService.sync());
        verify(repository, never()).save(any());
    }
}