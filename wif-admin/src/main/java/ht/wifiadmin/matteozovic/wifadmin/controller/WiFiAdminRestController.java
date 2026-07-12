package ht.wifiadmin.matteozovic.wifadmin.controller;

import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationRequest;
import ht.wifiadmin.matteozovic.wifadmin.wraper.dto.WiFiConfigurationResponse;
import ht.wifiadmin.matteozovic.wifadmin.service.WiFiConfigurationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.MessageFormat;

@RestController
@RequestMapping("/wifi-parameter")
public class WiFiAdminRestController {
    private static final Logger log = LoggerFactory.getLogger(WiFiAdminRestController.class);

    /*Za osnoni dio zadatka*/
    /*
    private final SOAPClient soapClient;

    public WiFiAdminRestController(SOAPClient soapClient) {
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
     */
    private final WiFiConfigurationService service;

    public WiFiAdminRestController(WiFiConfigurationService service) {
        this.service = service;
    }

    @GetMapping("/{cpeId}")
    public ResponseEntity<WiFiConfigurationResponse> getWiFiParameters(@PathVariable String cpeId){
        log.info(cpeId);
        WiFiConfigurationResponse response= service.getConfigurationFromDB(cpeId);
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
        WiFiConfigurationResponse response=service.updatePlatformAndDB(wiFiConfigurationRequest);
        return ResponseEntity.ok().body(response);
    }

}
