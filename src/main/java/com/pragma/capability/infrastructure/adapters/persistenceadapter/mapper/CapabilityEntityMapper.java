package com.pragma.capability.infrastructure.adapters.persistenceadapter.mapper;

import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CapabilityEntityMapper {

    @Mapping(target = "technologyIds", ignore = true)
    @Mapping(target = "technologies", ignore = true)
    Capability toModel(CapabilityEntity entity);

    CapabilityEntity toEntity(Capability capability);
}
