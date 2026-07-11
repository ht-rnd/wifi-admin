package hr.vviskov.wifiadmin.web;

import hr.vviskov.wifiadmin.domain.EncryptionType;
import hr.vviskov.wifiadmin.domain.WifiBand;
import hr.vviskov.wifiadmin.domain.WifiConfiguration;
import hr.vviskov.wifiadmin.web.generated.model.EncryptionTypeDto;
import hr.vviskov.wifiadmin.web.generated.model.WifiBandDto;
import hr.vviskov.wifiadmin.web.generated.model.WifiConfigurationDto;
import org.springframework.stereotype.Component;

@Component
class WifiWebMapper {

    WifiConfiguration toDomain(WifiConfigurationDto dto) {
        return new WifiConfiguration(
                dto.getCpeId(),
                WifiBand.valueOf(dto.getWifiBand().getValue()),
                dto.getSsid(),
                dto.getEncryptionType() == null
                        ? null
                        : EncryptionType.valueOf(dto.getEncryptionType().getValue()),
                dto.getPassword()
        );
    }

    WifiConfigurationDto toDto(WifiConfiguration domain) {
        WifiConfigurationDto dto = new WifiConfigurationDto(
                domain.cpeId(),
                WifiBandDto.fromValue(domain.wifiBand().name()),
                domain.ssid());
        if (domain.encryptionType() != null) {
            dto.setEncryptionType(EncryptionTypeDto.fromValue(domain.encryptionType().name()));
        }
        dto.setPassword(domain.password());
        return dto;
    }
}
