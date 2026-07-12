package com.luv2code.ht.wifiadmin.service;

import com.luv2code.ht.wifiadmin.entity.EncryptionType;
import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.exception.CpeNotFoundException;
import com.luv2code.ht.wifiadmin.soap.WifiPlatformSoapClient;
import com.luv2code.ht.wifiadmin.soap.WifiPlatformSoapMapper;
import com.luv2code.ht.wifiadmin.repository.WifiConfigurationRepository;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.rest.mapper.WifiConfigurationMapper;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WifiConfigurationServiceTest {

    @Mock
    private WifiConfigurationRepository wifiConfigurationRepository;

    @Mock
    private WifiConfigurationMapper wifiConfigurationMapper;

    @Mock
    private WifiPlatformSoapMapper wifiPlatformSoapMapper;

    @Mock
    private WifiPlatformSoapClient wifiPlatformSoapClient;

    @Mock
    private CryptoService cryptoService;

    @InjectMocks
    private WifiConfigurationService wifiConfigurationService;

    @Test
    void shouldReturnDtoWhenCpeExists() {
        String cpeId = "CPE-99";
        String encryptedPassword = "encryptedPassword";
        String decryptedPassword = "plainPassword";

        WifiConfiguration mockEntity = mock(WifiConfiguration.class);
        WifiConfigurationDTO mapperDto = new WifiConfigurationDTO(
                cpeId, WifiBand.BAND_5_GHZ, "MyHomeWiFi", EncryptionType.WPA2_PSK, encryptedPassword
        );

        when(mockEntity.getPassword()).thenReturn(encryptedPassword);

        when(wifiConfigurationRepository.findByCpeId(cpeId)).thenReturn(Optional.of(mockEntity));
        when(wifiConfigurationMapper.toDTO(mockEntity)).thenReturn(mapperDto);

        when(cryptoService.decrypt(encryptedPassword)).thenReturn(decryptedPassword);

        WifiConfigurationDTO resultDto = wifiConfigurationService.getWifiConfiguration(cpeId);

        assertThat(resultDto.password()).isEqualTo(decryptedPassword);
    }

    @Test
    void shouldThrowExceptionWhenCpeDoesNotExist() {
        String cpeId = "NON-EXISTENT";
        when(wifiConfigurationRepository.findByCpeId(cpeId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wifiConfigurationService.getWifiConfiguration(cpeId))
                .isInstanceOf(CpeNotFoundException.class)
                .hasMessage("WiFi configuration not found for CPE: " + cpeId);

        verify(wifiConfigurationRepository).findByCpeId(cpeId);
        verifyNoInteractions(wifiConfigurationMapper);
    }

    @Test
    void shouldReturnPageOfConfigurations() {
        Pageable pageable = PageRequest.of(0, 10);
        WifiConfiguration mockEntity = mock(WifiConfiguration.class);
        Page<WifiConfiguration> expectedPage = new PageImpl<>(List.of(mockEntity));

        when(wifiConfigurationRepository.findAll(pageable)).thenReturn(expectedPage);

        Page<WifiConfiguration> resultPage = wifiConfigurationService.getWifiConfigurations(pageable);

        assertThat(resultPage).isNotNull().hasSize(1);
        assertThat(resultPage.getContent().get(0)).isEqualTo(mockEntity);
        verify(wifiConfigurationRepository).findAll(pageable);
    }

    @Test
    void shouldSuccessfullyUpdateAndSynchronizeConfiguration() {
        String cpeId = "CPE-100";
        WifiConfigurationDTO inputDto = new WifiConfigurationDTO(
                cpeId, WifiBand.BAND_2_4_GHZ, "NewSSID", EncryptionType.WPA3_SAE, "rawPassword"
        );

        WifiConfiguration existingEntity = mock(WifiConfiguration.class);
        UpdateCpeIdRequest mockSoapRequest = new UpdateCpeIdRequest();
        UpdateCpeIdResponse mockSoapResponse = new UpdateCpeIdResponse();
        WifiConfiguration platformEntity = mock(WifiConfiguration.class);
        WifiConfiguration savedEntity = mock(WifiConfiguration.class);

        WifiConfigurationDTO intermediateDto = new WifiConfigurationDTO(
                cpeId, WifiBand.BAND_2_4_GHZ, "NewSSID", EncryptionType.WPA3_SAE, "encryptedToken"
        );

        when(wifiConfigurationRepository.findByCpeId(cpeId)).thenReturn(Optional.of(existingEntity));
        when(cryptoService.encrypt("rawPassword")).thenReturn("encryptedToken");
        when(wifiPlatformSoapMapper.toUpdateRequest(inputDto)).thenReturn(mockSoapRequest);
        when(wifiPlatformSoapClient.updateCpeId(mockSoapRequest)).thenReturn(mockSoapResponse);
        when(wifiPlatformSoapMapper.toEntity(mockSoapResponse)).thenReturn(platformEntity);

        when(platformEntity.getWifiBand()).thenReturn(WifiBand.BAND_2_4_GHZ);
        when(platformEntity.getSsid()).thenReturn("NewSSID");
        when(platformEntity.getEncryptionType()).thenReturn(EncryptionType.WPA3_SAE);

        when(wifiConfigurationRepository.save(existingEntity)).thenReturn(savedEntity);
        when(wifiConfigurationMapper.toDTO(savedEntity)).thenReturn(intermediateDto);

        when(savedEntity.getPassword()).thenReturn("encryptedToken");
        when(cryptoService.decrypt("encryptedToken")).thenReturn("rawPassword");

        WifiConfigurationDTO finalResultDto = wifiConfigurationService.updateWifiConfiguration(inputDto);

        assertThat(finalResultDto).isNotNull();
        assertThat(finalResultDto.cpeId()).isEqualTo(cpeId);
        assertThat(finalResultDto.password()).isEqualTo("rawPassword");

        verify(wifiConfigurationRepository).findByCpeId(cpeId);
        verify(cryptoService).encrypt("rawPassword");
        verify(wifiPlatformSoapMapper).toUpdateRequest(inputDto);
        verify(wifiPlatformSoapClient).updateCpeId(mockSoapRequest);
        verify(wifiPlatformSoapMapper).toEntity(mockSoapResponse);

        verify(existingEntity).updateConfiguration(
                WifiBand.BAND_2_4_GHZ, "NewSSID", EncryptionType.WPA3_SAE, "encryptedToken"
        );

        verify(wifiConfigurationRepository).save(existingEntity);
        verify(cryptoService).decrypt("encryptedToken");
    }
}