package com.pragma.capability.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Resumen de tecnología asociada (id y nombre)")
public class TechnologySummaryDTO {

    @Schema(description = "Identificador único de la tecnología", example = "1")
    private Long id;

    @Schema(description = "Nombre de la tecnología", example = "Java")
    private String name;
}
