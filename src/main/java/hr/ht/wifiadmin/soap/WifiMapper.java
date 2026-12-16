package hr.ht.wifiadmin.soap;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.soap.generated.WifiBandType;
import hr.ht.wifiadmin.soap.generated.WifiConfigurationType;

/**
 * Mapiranje istog poslovnog modela između REST DTO-a i JAXB klasa generiranih iz WSDL-a.
 * Enumi imaju iste vrijednosti u OpenAPI-ju i WSDL-u, ali JAXB imenuje Java konstante drugačije
 * (npr. WPA2_PSK → WPA_2_PSK), pa se mapira preko XML vrijednosti: {@code value()} / {@code fromValue()}.
 */
public final class WifiMapper {

    private WifiMapper() {
    }

    public static WifiConfigurationType toSoap(WifiConfigurationDto dto) {
        WifiConfigurationType soap = new WifiConfigurationType();
        soap.setCpeId(dto.cpeId());
        soap.setWifiBand(WifiBandType.fromValue(dto.wifiBand().name()));
        soap.setSsid(dto.ssid());
        if (dto.encryptionType() != null) {
            soap.setEncryptionType(
                    hr.ht.wifiadmin.soap.generated.EncryptionType.fromValue(dto.encryptionType().name()));
        }
        soap.setPassword(dto.password());
        return soap;
    }

    public static WifiConfigurationDto toDto(WifiConfigurationType soap) {
        return new WifiConfigurationDto(
                soap.getCpeId(),
                soap.getWifiBand() == null ? null : WifiBand.valueOf(soap.getWifiBand().value()),
                soap.getSsid(),
                soap.getEncryptionType() == null
                        ? EncryptionType.OPEN // OpenAPI: izostavljeno znači OPEN
                        : EncryptionType.valueOf(soap.getEncryptionType().value()),
                emptyToNull(soap.getPassword()));
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
