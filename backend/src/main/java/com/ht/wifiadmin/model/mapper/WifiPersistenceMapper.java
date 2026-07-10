package com.ht.wifiadmin.model.mapper;

import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.model.dto.WifiConfigurationSummaryDto;
import com.ht.wifiadmin.model.jpa.WifiConfigEntity;
import org.mapstruct.Mapping;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper between the REST DTO and the persisted {@link WifiConfigEntity}. Field names and enums
 * line up 1:1; the audit timestamps are set by the service, not mapped from the DTO.
 */
@Mapper(componentModel = "spring")
public interface WifiPersistenceMapper {

    @Mapping(target = "lastSyncedAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    WifiConfigEntity toEntity(WifiConfigurationDto dto);

    WifiConfigurationDto toDto(WifiConfigEntity entity);

    /** List-view projection: no password, plus {@code lastSyncedAt} (both field names line up with the entity). */
    WifiConfigurationSummaryDto toSummary(WifiConfigEntity entity);
}
