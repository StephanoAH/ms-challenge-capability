package com.pragma.capability.infrastructure.adapters.technologyadapter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExternalCapabilityTechnologiesDTO {
    private Long capabilityId;
    private List<ExternalTechnologySummaryDTO> technologies;
}
