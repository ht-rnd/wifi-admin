package com.luv2code.ht.wifiadmin.scheduler;

import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import com.luv2code.ht.wifiadmin.rest.mapper.WifiConfigurationMapper;
import com.luv2code.ht.wifiadmin.service.WifiConfigurationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CpeNightlySyncSchedulerTest {

    @Mock
    private WifiConfigurationService wifiConfigurationService;

    @Mock
    private WifiConfigurationMapper wifiConfigurationMapper;

    private CpeNightlySyncScheduler scheduler;

    private static final int BATCH_SIZE = 2;

    @BeforeEach
    void setUp() {
        scheduler = new CpeNightlySyncScheduler(
                wifiConfigurationService,
                wifiConfigurationMapper,
                BATCH_SIZE
        );
    }

    @Test
    void shouldProcessMultiplePagesSuccessfully() {
        WifiConfiguration config1 = mock(WifiConfiguration.class);
        WifiConfiguration config2 = mock(WifiConfiguration.class);
        WifiConfiguration config3 = mock(WifiConfiguration.class);

        WifiConfigurationDTO dto1 = mock(WifiConfigurationDTO.class);
        WifiConfigurationDTO dto2 = mock(WifiConfigurationDTO.class);
        WifiConfigurationDTO dto3 = mock(WifiConfigurationDTO.class);

        Pageable firstPageable = PageRequest.of(0, BATCH_SIZE);
        Pageable secondPageable = PageRequest.of(1, BATCH_SIZE);

        when(wifiConfigurationService.getWifiConfigurations(firstPageable))
                .thenReturn(new PageImpl<>(List.of(config1, config2)));

        when(wifiConfigurationService.getWifiConfigurations(secondPageable))
                .thenReturn(new PageImpl<>(List.of(config3)));

        when(wifiConfigurationMapper.toDTO(config1)).thenReturn(dto1);
        when(wifiConfigurationMapper.toDTO(config2)).thenReturn(dto2);
        when(wifiConfigurationMapper.toDTO(config3)).thenReturn(dto3);

        scheduler.runNightlySync();

        verify(wifiConfigurationService, times(1)).getWifiConfigurations(firstPageable);
        verify(wifiConfigurationService, times(1)).getWifiConfigurations(secondPageable);

        verify(wifiConfigurationService).updateWifiConfiguration(dto1);
        verify(wifiConfigurationService).updateWifiConfiguration(dto2);
        verify(wifiConfigurationService).updateWifiConfiguration(dto3);
    }

    @Test
    void shouldContinueProcessingWhenIndividualItemFails() {
        WifiConfiguration successConfig = mock(WifiConfiguration.class);
        WifiConfiguration failingConfig = mock(WifiConfiguration.class);

        WifiConfigurationDTO successDto = mock(WifiConfigurationDTO.class);
        WifiConfigurationDTO failingDto = mock(WifiConfigurationDTO.class);

        when(wifiConfigurationService.getWifiConfigurations(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(failingConfig, successConfig)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        when(wifiConfigurationMapper.toDTO(failingConfig)).thenReturn(failingDto);
        when(wifiConfigurationMapper.toDTO(successConfig)).thenReturn(successDto);

        when(failingConfig.getCpeId()).thenReturn("CPE-FAIL");
        when(wifiConfigurationService.updateWifiConfiguration(failingDto))
                .thenThrow(new RuntimeException("Database error or SOAP timeout"));

        scheduler.runNightlySync();

        verify(wifiConfigurationService).updateWifiConfiguration(failingDto);
        verify(wifiConfigurationService).updateWifiConfiguration(successDto);

        verify(wifiConfigurationService, times(2)).getWifiConfigurations(any(Pageable.class));
    }

    @Test
    void shouldStopImmediatelyWhenNoDataFound() {
        Pageable pageable = PageRequest.of(0, BATCH_SIZE);
        when(wifiConfigurationService.getWifiConfigurations(pageable))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        scheduler.runNightlySync();

        verify(wifiConfigurationService, times(1)).getWifiConfigurations(pageable);
        verifyNoInteractions(wifiConfigurationMapper);
        verify(wifiConfigurationService, never()).updateWifiConfiguration(any());
    }
}