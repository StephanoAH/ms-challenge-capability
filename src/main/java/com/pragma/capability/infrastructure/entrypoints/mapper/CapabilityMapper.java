package com.pragma.capability.infrastructure.entrypoints.mapper;

import com.pragma.capability.domain.model.BootcampCapabilities;
import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.model.PageResult;
import com.pragma.capability.domain.model.TechnologySummary;
import com.pragma.capability.infrastructure.entrypoints.dto.BootcampCapabilitiesDTO;
import com.pragma.capability.infrastructure.entrypoints.dto.CapabilityPageResponseDTO;
import com.pragma.capability.infrastructure.entrypoints.dto.CapabilityRequestDTO;
import com.pragma.capability.infrastructure.entrypoints.dto.CapabilityResponseDTO;
import com.pragma.capability.infrastructure.entrypoints.dto.TechnologySummaryDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CapabilityMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "technologies", ignore = true)
    Capability toDomain(CapabilityRequestDTO requestDTO);

    CapabilityResponseDTO toResponseDTO(Capability capability);

    TechnologySummaryDTO toTechnologySummaryDTO(TechnologySummary summary);

    CapabilityPageResponseDTO toPageResponseDTO(PageResult<Capability> pageResult);

    BootcampCapabilitiesDTO toBootcampCapabilitiesDTO(BootcampCapabilities bootcampCapabilities);
}
