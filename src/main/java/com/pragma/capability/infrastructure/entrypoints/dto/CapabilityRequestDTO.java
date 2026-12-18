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
@Schema(description = "Datos requeridos para registrar una nueva capacidad")
public class CapabilityRequestDTO {

    @Schema(description = "Nombre único de la capacidad (máx. 50 caracteres)", example = "Backend Java", maxLength = 50, requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Descripción de la capacidad (máx. 90 caracteres)", example = "Desarrollo de microservicios reactivos en Java", maxLength = 90, requiredMode = Schema.RequiredMode.REQUIRED)
    private String description;

    @Schema(description = "IDs de tecnologías asociadas (mínimo 3, máximo 20, sin repetir)", example = "[1, 2, 3]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> technologyIds;
}
