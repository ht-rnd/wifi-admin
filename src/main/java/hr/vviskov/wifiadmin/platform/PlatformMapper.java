package hr.vviskov.wifiadmin.platform;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.platform.generated.WifiBandType;
import hr.vviskov.wifiadmin.platform.generated.WifiConfigurationType;
import org.springframework.stereotype.Component;

@Component
class PlatformMapper {

    WifiConfigurationType toPlatform(WifiConfiguration domain) {
        WifiConfigurationType type = new WifiConfigurationType();
        type.setCpeId(domain.cpeId());
        type.setWifiBand(WifiBandType.valueOf(domain.wifiBand().name()));
        type.setSsid(domain.ssid());
        if (domain.encryptionType() != null) {
            type.setEncryptionType(
                    hr.vviskov.wifiadmin.platform.generated.EncryptionType.fromValue(domain.encryptionType().name())
            );
        }
        type.setPassword(domain.password());
        return type;
    }

    WifiConfiguration toDomain(WifiConfigurationType type) {
        return new WifiConfiguration(
                type.getCpeId(),
                WifiBand.valueOf(type.getWifiBand().name()),
                type.getSsid(),
                type.getEncryptionType() == null
                        ? null
                        : EncryptionType.valueOf(type.getEncryptionType().value()),
                type.getPassword()
        );
    }
}
