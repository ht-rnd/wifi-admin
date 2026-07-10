package com.ht.wifiadmin.model.mapper;

import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.platform.generated.EncryptionType;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

/**
 * MapStruct mapper between the REST DTO ({@link WifiConfigurationDto}) and the generated SOAP model
 * ({@link WifiConfigurationType}).
 *
 * <p>Field names line up 1:1 and {@code WifiBand} constants match by name, so MapStruct generates those
 * mappings. The one wrinkle is {@code EncryptionType}: {@code xjc} renames {@code WPA2_PSK} to
 * {@code WPA_2_PSK} on the generated enum, so we bridge the two enums through the XSD value (which equals
 * the DTO constant name) rather than relying on name-based matching. The OPEN default + password drop rule
 * lives in {@link #normalizePlatformConfig}.</p>
 */
@Mapper(componentModel = "spring")
public interface WifiMapper {

    /**
     * REST -> SOAP.
     */
    WifiConfigurationType toPlatform(WifiConfigurationDto dto);

    /**
     * SOAP -> REST.
     */
    WifiConfigurationDto toDto(WifiConfigurationType source);

    /**
     * REST -> SOAP enum, via the XSD value so the {@code WPA2_PSK}/{@code WPA_2_PSK} rename is transparent.
     */
    default EncryptionType toPlatformEncryption(com.ht.wifiadmin.model.dto.EncryptionType dto) {
        return dto == null ? null : EncryptionType.fromValue(dto.name());
    }

    /**
     * SOAP -> REST enum.
     */
    default com.ht.wifiadmin.model.dto.EncryptionType toDtoEncryption(EncryptionType platform) {
        return platform == null ? null : com.ht.wifiadmin.model.dto.EncryptionType.valueOf(platform.value());
    }

    @AfterMapping
    default void normalizePlatformConfig(WifiConfigurationDto dto, @MappingTarget WifiConfigurationType target) {
        if (target.getEncryptionType() == null) {
            target.setEncryptionType(EncryptionType.OPEN); // OpenAPI: omitted encryption means OPEN
        }
        if (target.getEncryptionType() == EncryptionType.OPEN) {
            target.setPassword(null); // OPEN networks carry no password
        }
    }
}
