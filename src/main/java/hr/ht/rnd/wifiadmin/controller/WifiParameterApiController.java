package hr.ht.rnd.wifiadmin.controller;

import hr.ht.rnd.wifiadmin.api.WifiParameterApi;
import hr.ht.rnd.wifiadmin.model.WifiConfiguration;
import hr.ht.rnd.wifiadmin.model.WifiBand;
import hr.ht.rnd.wifiadmin.model.EncryptionType;
import hr.ht.rnd.wifiadmin.service.WifiSoapClient;
import hr.ht.rnd.wifiadmin.wsdl.GetCpeIdResponse;
import hr.ht.rnd.wifiadmin.wsdl.UpdateCpeIdRequest;
import hr.ht.rnd.wifiadmin.wsdl.WifiConfigurationType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

@RestController
public class WifiParameterApiController implements WifiParameterApi {

    @Autowired
    private WifiSoapClient soapClient;

    @Override
    public ResponseEntity<WifiConfiguration> getWifiParameter(String cpeId) {
        GetCpeIdResponse soapResponse = soapClient.getWifiParameter(cpeId);

        if (soapResponse == null || soapResponse.getConfiguration() == null) {
            return ResponseEntity.notFound().build();
        }

        WifiConfigurationType soapConfig = soapResponse.getConfiguration();

        WifiConfiguration response = new WifiConfiguration();
        response.setCpeId(soapConfig.getCpeId());
        response.setSsid(soapConfig.getSsid());
        response.setPassword(soapConfig.getPassword());

        if (soapConfig.getWifiBand() != null) {
            response.setWifiBand(WifiBand.fromValue(soapConfig.getWifiBand().value()));
        }
        if (soapConfig.getEncryptionType() != null) {
            response.setEncryptionType(EncryptionType.fromValue(soapConfig.getEncryptionType().value()));
        }

        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<WifiConfiguration> putWifiParameter(@Valid WifiConfiguration wifiConfiguration) {
        if (wifiConfiguration.getEncryptionType() != EncryptionType.OPEN &&
                (wifiConfiguration.getPassword() == null || wifiConfiguration.getPassword().trim().isEmpty())) {
            return ResponseEntity.badRequest().build();
        }

        if (wifiConfiguration.getEncryptionType() == EncryptionType.OPEN &&
                wifiConfiguration.getPassword() != null && !wifiConfiguration.getPassword().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        UpdateCpeIdRequest soapRequest = new UpdateCpeIdRequest();
        WifiConfigurationType soapConfig = new WifiConfigurationType();

        soapConfig.setCpeId(wifiConfiguration.getCpeId());
        soapConfig.setSsid(wifiConfiguration.getSsid());
        soapConfig.setPassword(wifiConfiguration.getPassword());

        if (wifiConfiguration.getWifiBand() != null) {
            soapConfig.setWifiBand(hr.ht.rnd.wifiadmin.wsdl.WifiBandType.fromValue(wifiConfiguration.getWifiBand().getValue()));
        }
        if (wifiConfiguration.getEncryptionType() != null) {
            soapConfig.setEncryptionType(hr.ht.rnd.wifiadmin.wsdl.EncryptionType.fromValue(wifiConfiguration.getEncryptionType().getValue()));
        }

        soapRequest.setConfiguration(soapConfig);

        soapClient.updateWifiParameter(soapRequest);

        return ResponseEntity.ok(wifiConfiguration);
    }
}