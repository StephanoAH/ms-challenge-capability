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
@Schema(description = "Capacidad con su listado de tecnologías asociadas")
public class CapabilityResponseDTO {

    @Schema(description = "Identificador único de la capacidad", example = "1")
    private Long id;

    @Schema(description = "Nombre de la capacidad", example = "Backend Java")
    private String name;

    @Schema(description = "Descripción de la capacidad", example = "Desarrollo de microservicios reactivos en Java")
    private String description;

    @Schema(description = "Listado de tecnologías asociadas (solo id y nombre)")
    private List<TechnologySummaryDTO> technologies;
}
