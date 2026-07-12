package com.luv2code.ht.wifiadmin.soap;

import com.luv2code.ht.wifiadmin.entity.WifiBand;
import com.luv2code.ht.wifiadmin.entity.WifiConfiguration;
import com.luv2code.ht.wifiadmin.rest.dto.WifiConfigurationDTO;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.UpdateCpeIdResponse;
import local.wifi_admin.platform.v1.WifiBandType;
import local.wifi_admin.platform.v1.WifiConfigurationType;
import org.springframework.stereotype.Component;

@Component
public class WifiPlatformSoapMapper {

    public UpdateCpeIdRequest toUpdateRequest(WifiConfigurationDTO dto) {
        var request = new UpdateCpeIdRequest();

        var soapConfiguration = new WifiConfigurationType();
        soapConfiguration.setCpeId(dto.cpeId());
        soapConfiguration.setWifiBand(WifiBandType.valueOf(dto.wifiBand().name()));
        soapConfiguration.setSsid(dto.ssid());
        soapConfiguration.setEncryptionType(mapEncryptionType(dto.encryptionType()));
        soapConfiguration.setPassword(dto.password());

        request.setConfiguration(soapConfiguration);
        return request;
    }

    public WifiConfiguration toEntity(UpdateCpeIdResponse response) {
        return toEntity(response.getConfiguration());
    }

    private WifiConfiguration toEntity(WifiConfigurationType config) {
        return WifiConfiguration.builder()
                .cpeId(config.getCpeId())
                .wifiBand(WifiBand.valueOf(config.getWifiBand().name()))
                .ssid(config.getSsid())
                .encryptionType(mapEncryptionType(config.getEncryptionType()))
                .password(config.getPassword())
                .build();
    }

    private com.luv2code.ht.wifiadmin.entity.EncryptionType mapEncryptionType(
            local.wifi_admin.platform.v1.EncryptionType encryptionType
    ) {
        return switch (encryptionType) {
            case OPEN ->
                    com.luv2code.ht.wifiadmin.entity.EncryptionType.OPEN;

            case WEP ->
                    com.luv2code.ht.wifiadmin.entity.EncryptionType.WEP;

            case WPA_PSK ->
                    com.luv2code.ht.wifiadmin.entity.EncryptionType.WPA_PSK;

            case WPA_2_PSK ->
                    com.luv2code.ht.wifiadmin.entity.EncryptionType.WPA2_PSK;

            case WPA_3_SAE ->
                    com.luv2code.ht.wifiadmin.entity.EncryptionType.WPA3_SAE;

            case WPA_2_ENTERPRISE ->
                    com.luv2code.ht.wifiadmin.entity.EncryptionType.WPA2_ENTERPRISE;
        };
    }

    private local.wifi_admin.platform.v1.EncryptionType mapEncryptionType(
            com.luv2code.ht.wifiadmin.entity.EncryptionType encryptionType
    ) {
        return switch (encryptionType) {
            case OPEN ->
                    local.wifi_admin.platform.v1.EncryptionType.OPEN;

            case WEP ->
                    local.wifi_admin.platform.v1.EncryptionType.WEP;

            case WPA_PSK ->
                    local.wifi_admin.platform.v1.EncryptionType.WPA_PSK;

            case WPA2_PSK ->
                    local.wifi_admin.platform.v1.EncryptionType.WPA_2_PSK;

            case WPA3_SAE ->
                    local.wifi_admin.platform.v1.EncryptionType.WPA_3_SAE;

            case WPA2_ENTERPRISE ->
                    local.wifi_admin.platform.v1.EncryptionType.WPA_2_ENTERPRISE;
        };
    }
}