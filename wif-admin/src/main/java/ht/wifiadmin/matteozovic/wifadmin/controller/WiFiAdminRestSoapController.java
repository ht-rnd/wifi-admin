package ht.wifiadmin.matteozovic.wifadmin.controller;

import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.dto.WiFiConfigurationResponse;

import ht.wifiadmin.matteozovic.wifadmin.wrapper.client.SOAPClient;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.MessageFormat;

@RestController
@RequestMapping("/soap/wifi-parameter")
public class WiFiAdminRestSoapController {
    private static final Logger log = LoggerFactory.getLogger(WiFiAdminRestSoapController.class);

    /*Za osnoni dio zadatka*/

    private final SOAPClient soapClient;

    public WiFiAdminRestSoapController(SOAPClient soapClient) {
        this.soapClient = soapClient;
    }



    @GetMapping("/{cpeId}")
    public ResponseEntity<WiFiConfigurationResponse> getWiFiParameters(@PathVariable String cpeId){
        log.info(cpeId);
        WiFiConfigurationResponse response= soapClient.getWiFiConfiguration(cpeId);
        return ResponseEntity.ok().body(response);
    }
    @PutMapping
    public ResponseEntity<WiFiConfigurationResponse> putWiFiParameters(@Valid @RequestBody WiFiConfigurationRequest wiFiConfigurationRequest){
        log.info(MessageFormat.format("PUT /wifi-parameter parameters: cpeId={0}, " +
                        "wifiBand={1}, " +
                        "ssid={2}, " +
                        "encryptionType={3}, " +
                        "password=*********",
                wiFiConfigurationRequest.cpeId(),
                wiFiConfigurationRequest.wifiBand(),
                wiFiConfigurationRequest.ssid(),
                wiFiConfigurationRequest.encryptionType()

        ));
        WiFiConfigurationResponse response=soapClient.putWiFiConfiguration(wiFiConfigurationRequest);
        return ResponseEntity.ok().body(response);
    }



}
