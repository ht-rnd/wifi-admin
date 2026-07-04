package hr.telekom.wifi_admin.mapper;

import hr.telekom.wifi_admin.domain.enums.EncryptionType;
import hr.telekom.wifi_admin.domain.enums.WifiBand;
import hr.telekom.wifi_admin.domain.WifiConfiguration;
import hr.telekom.wifi_admin.infrastructure.soap.generated.WifiBandType;
import hr.telekom.wifi_admin.infrastructure.soap.generated.WifiConfigurationType;
import org.springframework.stereotype.Component;

@Component
public class WifiSoapMapper {

    public WifiConfiguration toDomain(WifiConfigurationType soap) {
        EncryptionType encryptionType = soap.getEncryptionType() == null
                ? EncryptionType.OPEN
                : EncryptionType.valueOf(soap.getEncryptionType().value());

        return new WifiConfiguration(
                soap.getCpeId(),
                WifiBand.valueOf(soap.getWifiBand().value()),
                soap.getSsid(),
                encryptionType,
                blankToNull(soap.getPassword())
        );
    }

    public WifiConfigurationType toSoap(WifiConfiguration configuration) {
        WifiConfigurationType soap = new WifiConfigurationType();
        soap.setCpeId(configuration.cpeId());
        soap.setWifiBand(WifiBandType.fromValue(configuration.wifiBand().name()));
        soap.setSsid(configuration.ssid());
        soap.setEncryptionType(hr.telekom.wifi_admin.infrastructure.soap.generated.EncryptionType.fromValue(
                configuration.encryptionType().name()
        ));
        soap.setPassword(configuration.password());
        return soap;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
