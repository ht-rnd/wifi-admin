package hr.ht.wifi_admin.mapper;

import hr.ht.wifi_admin.dto.WifiParameterRequest;
import hr.ht.wifi_admin.dto.WifiParameterResponse;
import hr.ht.wifi_admin.entity.WifiConfigurationEntity;
import hr.ht.wifi_admin.enumeration.Encryption;
import hr.ht.wifi_admin.service.PasswordEncryptionService;
import hr.ht.wifi_admin.soap.gen.EncryptionType;
import hr.ht.wifi_admin.soap.gen.WifiConfigurationType;
import org.mapstruct.AfterMapping;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ValueMapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface WifiConfigurationMapper {

    WifiConfigurationType requestToSoap(WifiParameterRequest request);

    WifiParameterRequest soapToRequest(WifiConfigurationType wifiConfigurationType);

    WifiParameterResponse soapToResponse(WifiConfigurationType wifiConfigurationType);

    @Mapping(target = "password", expression = "java(passwordEncryptionService.decrypt(entity.getPassword()))")
    WifiParameterResponse entityToResponse(WifiConfigurationEntity entity, @Context PasswordEncryptionService passwordEncryptionService);

    @Mapping(target = "id", ignore = true)
    WifiConfigurationEntity soapToEntity(WifiConfigurationType wifiConfigurationType);

    List<WifiConfigurationEntity> soapToEntity(List<WifiConfigurationType> wifiConfigurationTypes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "cpeId", ignore = true)
    @Mapping(target = "password", ignore = true)
    void updateEntityFromRequest(WifiParameterRequest request, @MappingTarget WifiConfigurationEntity entity,
                                  @Context PasswordEncryptionService passwordEncryptionService);

    @AfterMapping
    default void encryptPassword(WifiParameterRequest request, @MappingTarget WifiConfigurationEntity entity,
                                  @Context PasswordEncryptionService passwordEncryptionService) {
        entity.setPassword(passwordEncryptionService.encrypt(request.password()));
    }

    @ValueMapping(source = "WPA2_PSK", target = "WPA_2_PSK")
    @ValueMapping(source = "WPA3_SAE", target = "WPA_3_SAE")
    @ValueMapping(source = "WPA2_ENTERPRISE", target = "WPA_2_ENTERPRISE")
    EncryptionType encryptionToSoap(Encryption encryption);

    @ValueMapping(source = "WPA_2_PSK", target = "WPA2_PSK")
    @ValueMapping(source = "WPA_3_SAE", target = "WPA3_SAE")
    @ValueMapping(source = "WPA_2_ENTERPRISE", target = "WPA2_ENTERPRISE")
    Encryption soapToEncryption(EncryptionType encryptionType);
}