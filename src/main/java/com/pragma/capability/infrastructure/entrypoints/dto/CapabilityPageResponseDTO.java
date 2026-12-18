package com.pragma.capability.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Respuesta paginada de capacidades")
public class CapabilityPageResponseDTO {

    private List<CapabilityResponseDTO> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
}
