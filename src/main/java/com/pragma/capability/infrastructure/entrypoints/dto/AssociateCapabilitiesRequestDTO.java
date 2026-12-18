package com.pragma.capability.infrastructure.entrypoints.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssociateCapabilitiesRequestDTO {
    private List<Long> capabilityIds;
}
