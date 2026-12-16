package hr.ht.wifiadmin.soap;

import hr.ht.wifiadmin.api.dto.EncryptionType;
import hr.ht.wifiadmin.api.dto.WifiBand;
import hr.ht.wifiadmin.api.dto.WifiConfigurationDto;
import hr.ht.wifiadmin.soap.generated.WifiBandType;
import hr.ht.wifiadmin.soap.generated.WifiConfigurationType;

/**
 * Mapiranje istog poslovnog modela između REST DTO-a i JAXB klasa generiranih iz WSDL-a.
 * Koristi ga samo {@link WifiPlatformClient}, pa je vidljiv samo unutar ovog paketa.
 *
 * <p>Enumi imaju iste vrijednosti u OpenAPI-ju i WSDL-u, ali JAXB imenuje Java konstante drugačije
 * (npr. WPA2_PSK → WPA_2_PSK), pa se mapira preko XML vrijednosti: {@code value()} / {@code fromValue()}.
 */
final class WifiMapper {

    private WifiMapper() {
    }

    static WifiConfigurationType toSoap(WifiConfigurationDto dto) {
        WifiConfigurationType soap = new WifiConfigurationType();
        soap.setCpeId(dto.cpeId());
        soap.setWifiBand(WifiBandType.fromValue(dto.wifiBand().name()));
        soap.setSsid(dto.ssid());
        soap.setEncryptionType(toSoapEncryption(dto.encryptionType()));
        soap.setPassword(dto.password());
        return soap;
    }

    static WifiConfigurationDto toDto(WifiConfigurationType soap) {
        return new WifiConfigurationDto(
                soap.getCpeId(),
                soap.getWifiBand() == null ? null : WifiBand.valueOf(soap.getWifiBand().value()),
                soap.getSsid(),
                toApiEncryption(soap.getEncryptionType()),
                emptyToNull(soap.getPassword()));
    }

    // Isto ime enuma postoji u REST i SOAP modelu, pa se SOAP verzija piše punim imenom.

    private static hr.ht.wifiadmin.soap.generated.EncryptionType toSoapEncryption(EncryptionType encryption) {
        return encryption == null
                ? null
                : hr.ht.wifiadmin.soap.generated.EncryptionType.fromValue(encryption.name());
    }

    private static EncryptionType toApiEncryption(hr.ht.wifiadmin.soap.generated.EncryptionType encryption) {
        return encryption == null
                ? EncryptionType.OPEN // OpenAPI: izostavljeno znači OPEN
                : EncryptionType.valueOf(encryption.value());
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
