package ht.wifiadmin.matteozovic.wifadmin.soap;

import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.WiFiBand;
import ht.wifiadmin.matteozovic.wifadmin.wraper.soap.WiFiSoapMapper;
import local.wifi_admin.platform.v1.EncryptionType;
import local.wifi_admin.platform.v1.UpdateCpeIdRequest;
import local.wifi_admin.platform.v1.WifiBandType;
import local.wifi_admin.platform.v1.WifiConfigurationType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WiFiSoapMapperTest {

    private final WiFiSoapMapper mapper = new WiFiSoapMapper();

    @Test
    void toSoapUpdateRequest_mapsAllFieldsToSoapConfiguration() {
        WiFiConfigurationRequest dto = new WiFiConfigurationRequest(
                "CPE_001",
                WiFiBand.BAND_2_4_GHZ,
                "Office-2G",
                Encryption.WPA2_PSK,
                "seed-wifi-01"
        );

        UpdateCpeIdRequest soapRequest = mapper.toSoapUpdateRequest(dto);

        assertNotNull(soapRequest);
        WifiConfigurationType configuration = soapRequest.getConfiguration();
        assertNotNull(configuration);
        assertEquals("CPE_001", configuration.getCpeId());
        assertEquals(WifiBandType.BAND_2_4_GHZ, configuration.getWifiBand());
        assertEquals("Office-2G", configuration.getSsid());
        assertEquals(EncryptionType.WPA_2_PSK, configuration.getEncryptionType());
        assertEquals("WPA2_PSK", configuration.getEncryptionType().value());
        assertEquals("seed-wifi-01", configuration.getPassword());
    }

    @Test
    void toSoapUpdateRequest_whenEncryptionTypeIsNull_defaultsToOpen() {
        WiFiConfigurationRequest dto = new WiFiConfigurationRequest(
                "CPE_002",
                WiFiBand.BAND_5_GHZ,
                "Guest-5G",
                null,
                null
        );

        UpdateCpeIdRequest soapRequest = mapper.toSoapUpdateRequest(dto);

        assertNotNull(soapRequest.getConfiguration());
        assertEquals("CPE_002", soapRequest.getConfiguration().getCpeId());
        assertEquals(WifiBandType.BAND_5_GHZ, soapRequest.getConfiguration().getWifiBand());
        assertEquals("Guest-5G", soapRequest.getConfiguration().getSsid());
        assertEquals(EncryptionType.OPEN, soapRequest.getConfiguration().getEncryptionType());
    }
}
