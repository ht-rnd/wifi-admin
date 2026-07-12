package ht.wifiadmin.matteozovic.wifadmin.wraper.soap;

import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.WiFiBand;
import local.wifi_admin.platform.v1.EncryptionType;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.WifiBandType;
import local.wifi_admin.platform.v1.WifiConfigurationType;
import org.springframework.stereotype.Component;

@Component
public class WiFiSoapMapper {

    public UpdateCpeIdRequest toSoapUpdateRequest(WiFiConfigurationRequest dto) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();

        WifiConfigurationType config = new WifiConfigurationType();
        config.setCpeId(dto.cpeId());
        config.setWifiBand(toSoapWifiBand(dto.wifiBand()));
        config.setSsid(dto.ssid());
        config.setEncryptionType(toSoapEncryptionType(dto.encryptionType()));
        config.setPassword(dto.password());

        request.setConfiguration(config);

        return request;
    }

    private local.wifi_admin.platform.v1.WifiBandType toSoapWifiBand(WiFiBand wifiBand) {
        if (wifiBand == null) {
            return null;
        }

        return switch (wifiBand) {
            case BAND_2_4_GHZ -> WifiBandType.BAND_2_4_GHZ;
            case BAND_5_GHZ -> WifiBandType.BAND_5_GHZ;
        };
    }

    private local.wifi_admin.platform.v1.EncryptionType toSoapEncryptionType(
            Encryption encryptionType
    ) {
        if (encryptionType == null) {
            return EncryptionType.OPEN;
        }

        return switch (encryptionType) {
            case OPEN -> EncryptionType.OPEN;
            case WEP -> EncryptionType.WEP;
            case WPA_PSK -> EncryptionType.WPA_PSK;
            case WPA2_PSK -> EncryptionType.WPA_2_PSK;
            case WPA3_SAE -> EncryptionType.WPA_3_SAE;
            case WPA2_ENTERPRISE -> EncryptionType.WPA_2_ENTERPRISE;
        };
    }
}