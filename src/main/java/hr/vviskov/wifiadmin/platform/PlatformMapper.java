package hr.vviskov.wifiadmin.platform;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.domain.exception.PlatformException;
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
                toWifiBand(type.getWifiBand()),
                type.getSsid(),
                type.getEncryptionType() == null
                        ? null
                        : toEncryptionType(type.getEncryptionType()),
                type.getPassword()
        );
    }

    private static WifiBand toWifiBand(WifiBandType raw) {
        try {
            return WifiBand.valueOf(raw.name());
        } catch (IllegalArgumentException e) {
            throw new PlatformException("Unknown wifi band from platform: " + raw.name(), e);
        }
    }

    private static EncryptionType toEncryptionType(hr.vviskov.wifiadmin.platform.generated.EncryptionType raw) {
        try {
            return EncryptionType.valueOf(raw.value());
        } catch (IllegalArgumentException e) {
            throw new PlatformException("Unknown encryption type from platform: " + raw.value(), e);
        }
    }
}
