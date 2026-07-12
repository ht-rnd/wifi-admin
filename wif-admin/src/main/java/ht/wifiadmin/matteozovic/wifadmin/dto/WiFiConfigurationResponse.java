package ht.wifiadmin.matteozovic.wifadmin.dto;


import ht.wifiadmin.matteozovic.wifadmin.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.dto.constant.WiFiBand;


public record WiFiConfigurationResponse(String cpeId,
                                        WiFiBand wifiBand,
                                        String ssid,
                                        Encryption encryptionType,
                                        String password) {

}
