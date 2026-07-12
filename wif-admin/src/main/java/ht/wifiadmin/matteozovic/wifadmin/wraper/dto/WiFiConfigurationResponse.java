package ht.wifiadmin.matteozovic.wifadmin.wraper.dto;


import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.Encryption;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.constant.WiFiBand;


public record WiFiConfigurationResponse(String cpeId,
                                        WiFiBand wifiBand,
                                        String ssid,
                                        Encryption encryptionType,
                                        String password) {

}
